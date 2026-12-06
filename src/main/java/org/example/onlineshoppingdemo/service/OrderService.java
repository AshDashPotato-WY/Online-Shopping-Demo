package org.example.onlineshoppingdemo.service;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.exception.MQBrokerException;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.remoting.exception.RemotingException;
import org.example.onlineshoppingdemo.db.dao.OnlineShoppingCommodityDao;
import org.example.onlineshoppingdemo.db.dao.OnlineShoppingOrderDao;
import org.example.onlineshoppingdemo.db.po.OnlineShoppingCommodity;
import org.example.onlineshoppingdemo.db.po.OnlineShoppingOrder;
import org.example.onlineshoppingdemo.service.mq.RocketMQService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.UUID;

@Service
@Slf4j
public class OrderService {
    @Resource
    private OnlineShoppingOrderDao orderDao;

    @Resource
    private OnlineShoppingCommodityDao commodityDao;
    @Autowired
    private RedisService redisService;

    @Resource
    RocketMQService rocketMQService;

    @Transactional(rollbackFor = Exception.class)
    public OnlineShoppingOrder createOnlineShoppingOrderOrin(long userId, long commodityId) {
        // query commodity to make sure it is available >= 0
        OnlineShoppingCommodity commodity = commodityDao.selectByCommodityId(commodityId);
        Integer availableStock = commodity.getAvailableStock();
        if(availableStock >0) {
            // available - 1
            availableStock--;
            commodity.setAvailableStock(availableStock);
            commodityDao.updateCommodity(commodity);
            return createOrder(userId, commodityId, true);
        } else {
            log.warn("commodity out of stock, commodityId:" + commodity.getCommodityId());
            return null;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public OnlineShoppingOrder createOnlineShoppingOrderOneSQL(long userId, long commodityId) {
        // query commodity to make sure it is available >= 0
       boolean result = commodityDao.deductStock(commodityId); // 0 : no available, 1 : success available -1
        if(result) {
            // create order
            return createOrder(userId, commodityId, true);
        } else {
            log.warn("commodity out of stock, commodityId:" + commodityId);
            return null;
        }
    }

    @Transactional(rollbackFor = Exception.class)
    public OnlineShoppingOrder createOnlineShoppingOrderRedis(long userId, long commodityId) {
        // 1k:sql 10k:ddb 100k:redis
        String redisKey = "online_shopping_commodity_" + commodityId;
        long result = redisService.deductStock(redisKey);
        if(result >= 0) {
            // create order
            return createOnlineShoppingOrderOrin(userId, commodityId);
        } else {
            log.warn("commodity out of stock, commodityId:" + commodityId);
            return null;
        }
    }

    public OnlineShoppingOrder createOnlineShoppingOrderFinal(long userId,
                                                              long commodityId) throws MQBrokerException, RemotingException, InterruptedException, MQClientException {
        // 1K SQL   10K ddb    100K redis
        String redisKey = "online_shopping_commodity:" + commodityId;
        long ret = redisService.deductStock(redisKey); // redis read oper
        if (ret >= 0) {
//            return createOnlineShoppingOrderOneSQL(userId, commodityId);  // Write operation distribution.
            OnlineShoppingOrder order = createOrder(commodityId, userId, false);
            rocketMQService.sendFIFOMessage("createOrder", JSON.toJSONString(order));
            log.info("Place order successfully");
            return order;
        }
        log.warn("commodity out of stock, commodityId:" + commodityId);
        return null;
    }

    private OnlineShoppingOrder createOrder(long userId, long commodityId,  boolean shouldSaveToDB) {
        // create Order instance
        OnlineShoppingOrder order = OnlineShoppingOrder.builder()
                .commodityId(commodityId)
                .orderNo(UUID.randomUUID().toString())
                .userId(userId)
                .orderAmount(1L)
                .orderStatus(1)
                // 1. pending payment
                // 2. finish payment
                // 99. overtime order
                .createTime(new Date())
                .build();
        // insert order into DB
        if(shouldSaveToDB) {
            orderDao.insertOrder(order);
        }
        return order;
    }

    public OnlineShoppingOrder queryOrder(String orderNum) {
        return orderDao.queryOrderByOrderNum(orderNum);
    }

    public int updateOrder(OnlineShoppingOrder onlineShoppingOrder) {
        return orderDao.updateOrder(onlineShoppingOrder);
    }

    public OnlineShoppingOrder createOnlineShoppingOrderDistributedLock(long userId, long commodityId) {
        // try to acquire a lock
        String requestId = UUID.randomUUID().toString();
        boolean lockAcquired = redisService.tryToGetDistributedLock(commodityId, requestId, 5000);
        // if lock gets acquired
        if(lockAcquired) {
             OnlineShoppingOrder order = createOnlineShoppingOrderOrin(userId, commodityId);
             redisService.releaseDistributedLock(commodityId, requestId);
             return order;
        }
        // else try again later
        else {
            return null;
        }

    }
}
