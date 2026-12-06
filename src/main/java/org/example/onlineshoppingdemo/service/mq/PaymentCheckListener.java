package org.example.onlineshoppingdemo.service.mq;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.consumer.DefaultMQPushConsumer;
import org.apache.rocketmq.common.message.MessageExt;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.apache.rocketmq.spring.core.RocketMQPushConsumerLifecycleListener;
import org.example.onlineshoppingdemo.db.dao.OnlineShoppingCommodityDao;
import org.example.onlineshoppingdemo.db.dao.OnlineShoppingOrderDao;
import org.example.onlineshoppingdemo.db.po.OnlineShoppingOrder;
import org.example.onlineshoppingdemo.service.RedisService;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RocketMQMessageListener(topic = "paymentCheck", consumerGroup = "paymentCheckGroup")
public class PaymentCheckListener implements RocketMQListener<MessageExt>, RocketMQPushConsumerLifecycleListener {
    @Resource
    OnlineShoppingCommodityDao onlineShoppingCommodityDao;

    @Resource
    OnlineShoppingOrderDao onlineShoppingOrderDao;

    @Resource
    RedisService redisService;

    @Override
    public void onMessage(MessageExt messageExt) {
        String orderString = new String(messageExt.getBody());
        log.info("Receive order message: {}", orderString);

        OnlineShoppingOrder originOrder = JSON.parseObject(orderString, OnlineShoppingOrder.class);
        OnlineShoppingOrder updatedOrder = onlineShoppingOrderDao.queryOrderByOrderNum(originOrder.getOrderNo());
        if (updatedOrder.getOrderStatus() == 2 && updatedOrder.getPayTime()!= null) {
            // DO nothing since user already make payment
            log.info("Order has finished payment for order:" + originOrder.getOrderNo());
        } else {
            // rollback available stock , update DB available count, update Redis available count
            log.info("Didn't pay the order on time, order number：{}", updatedOrder.getOrderNo());
            updatedOrder.setOrderStatus(99);
            onlineShoppingOrderDao.updateOrder(updatedOrder);
            onlineShoppingCommodityDao.revertStock(updatedOrder.getCommodityId());
            String redisKey = "online_shopping_commodity:" + updatedOrder.getCommodityId();
            long currentStock = redisService.revertStock(redisKey);
            log.info("Redis revert commodityId {}, current Available Count：{}",
                    updatedOrder.getCommodityId(),
                    currentStock);
        }
    }

    @Override
    public void prepareStart(DefaultMQPushConsumer consumer) {
        consumer.setConsumeThreadMax(1);
        consumer.setConsumeThreadMin(1);
        consumer.setConsumeTimeout(1);
        consumer.setMaxReconsumeTimes(2);
    }
}
