package org.example.onlineshoppingdemo.service.mq;

import jakarta.annotation.Resource;
import org.apache.rocketmq.client.exception.MQBrokerException;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.remoting.exception.RemotingException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

class RocketMQServiceTest {

    @Resource
    RocketMQService rocketMQService;

    @BeforeEach
    void setUp() {
    }

    @Test
    void sendMessage() {
        int i = 10;
        while (i>0) {
            i--;
            rocketMQService.sendMessage("consumerTopic",
                    "message " + i + " : Today is " + new Date());
        }
    }


    @Test
    void sendFIFOMessage() throws MQBrokerException, RemotingException, InterruptedException, MQClientException {
        int i = 10;
        while (i>0) {
            i--;
            rocketMQService.sendFIFOMessage("consumerTopic",
                    "message " + i + " : Today is " + new Date());
        }
    }


    @Test
    void sendRetryMessage() throws MQBrokerException, RemotingException, InterruptedException, MQClientException {

        rocketMQService.sendFIFOMessage("consumerTopic",
                "message " + 1 + " : Today is " + new Date());
    }
}