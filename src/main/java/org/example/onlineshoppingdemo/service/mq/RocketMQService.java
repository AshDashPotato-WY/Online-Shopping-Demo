package org.example.onlineshoppingdemo.service.mq;

import jakarta.annotation.Resource;
import org.apache.rocketmq.client.exception.MQBrokerException;
import org.apache.rocketmq.client.exception.MQClientException;
import org.apache.rocketmq.common.message.Message;
import org.apache.rocketmq.remoting.exception.RemotingException;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Service;

@Service
public class RocketMQService {
    @Resource
    RocketMQTemplate rocketMQTemplate;

    public void sendMessage(String topic, String message) {
        Message msg = new Message(topic, message.getBytes());
        try {
            rocketMQTemplate.getProducer().send(msg);
        } catch (MQClientException e) {
            throw new RuntimeException(e);
        } catch (RemotingException e) {
            throw new RuntimeException(e);
        } catch (MQBrokerException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public void sendDelayMessage(String topic, String message, int delayTimeLevel) {
        Message msg = new Message(topic, message.getBytes());
        // messageDelayLevel=1s 5s 10s 30s 1m 2m 3m 4m 5m 6m 7m 8m 9m 10m 20m 30m 1h 2h
        msg.setDelayTimeLevel(delayTimeLevel);
        try {
            rocketMQTemplate.getProducer().send(msg);
        } catch (MQClientException e) {
            throw new RuntimeException(e);
        } catch (RemotingException e) {
            throw new RuntimeException(e);
        } catch (MQBrokerException e) {
            throw new RuntimeException(e);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public void sendFIFOMessage(String topic, String messageBody) throws MQBrokerException, RemotingException, InterruptedException, MQClientException {
        Message msg = new Message(topic, messageBody.getBytes());
        rocketMQTemplate.getProducer()
                .send(msg,
                        (mqs, message, arg) -> mqs.get(0), null);
    }
}
