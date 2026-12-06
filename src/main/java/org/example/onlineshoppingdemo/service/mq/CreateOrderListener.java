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
import org.springframework.stereotype.Component;

import java.util.concurrent.locks.LockSupport;

@Component
@Slf4j
@RocketMQMessageListener(topic = "createOrder", consumerGroup = "createOrderGroup")
public class CreateOrderListener implements RocketMQListener<MessageExt>, RocketMQPushConsumerLifecycleListener {
    @Resource
    OnlineShoppingCommodityDao onlineShoppingCommodityDao;

    @Resource
    OnlineShoppingOrderDao onlineShoppingOrderDao;

    @Resource
    RocketMQService rocketMQService;

    @Override
    public void onMessage(MessageExt messageExt) {
        String orderString = new String(messageExt.getBody());
        log.info("Receive order message: {}", orderString);

        long nanos = 1_000_000_000L; // seconds in nanoseconds
        LockSupport.parkNanos(nanos);

        OnlineShoppingOrder order = JSON.parseObject(orderString, OnlineShoppingOrder.class);
        boolean ret = onlineShoppingCommodityDao.deductStock(order.getCommodityId());
        if (ret) {
            onlineShoppingOrderDao.insertOrder(order);
            log.info("Create order has been success update in DB:" + order);
            rocketMQService.sendDelayMessage("paymentCheck", JSON.toJSONString(order), 4);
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
