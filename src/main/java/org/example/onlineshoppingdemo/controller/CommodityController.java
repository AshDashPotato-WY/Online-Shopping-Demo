package org.example.onlineshoppingdemo.controller;

import com.alibaba.csp.sentinel.Entry;
import com.alibaba.csp.sentinel.EntryType;
import com.alibaba.csp.sentinel.SphU;
import com.alibaba.csp.sentinel.slots.block.RuleConstant;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRule;
import com.alibaba.csp.sentinel.slots.block.flow.FlowRuleManager;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import org.example.onlineshoppingdemo.db.dao.OnlineShoppingCommodityDao;
import org.example.onlineshoppingdemo.db.po.OnlineShoppingCommodity;
import org.example.onlineshoppingdemo.service.EsService;
import org.example.onlineshoppingdemo.service.RedisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Controller
public class CommodityController {

    @Resource
    OnlineShoppingCommodityDao onlineShoppingCommodityDao;

    @Resource
    private EsService esService;
    @Autowired
    private RedisService redisService;

    @RequestMapping("/addItem")
    public String addCommodity(){
        return "add_commodity";
    }

    @PostMapping("/commodities")
    public String HandleAddCommodity(@RequestParam("commodityId") long commodityId,
                                     @RequestParam("commodityName") String commodityName,
                                     @RequestParam("commodityDesc") String commodityDesc,
                                     @RequestParam("price") int price,
                                     @RequestParam("creatorUserId") long creatorUserId,
                                     @RequestParam("availableStock") int availableStock,
                                     Map<String, Object> resultMap) throws IOException {
        OnlineShoppingCommodity commodity = OnlineShoppingCommodity.builder()
                .commodityName(commodityName)
                .commodityId(commodityId)
                .commodityDesc(commodityDesc)
                .price(price)
                .creatorUserId(creatorUserId)
                .availableStock(availableStock)
                .lockStock(0)
                .totalStock(availableStock)
                .build();
        onlineShoppingCommodityDao.insertCommodity(commodity);
        String redisKey = "online_shopping_commodity: " + commodity.getCommodityId();
        redisService.setValue(redisKey, commodity.getAvailableStock().toString());
        esService.insertCommodity(commodity);
        resultMap.put("abc", commodity);
        return "add_commodity_success";
    }

    @GetMapping("/")
    public String index(Map<String, Object> resultMap) {
            List<OnlineShoppingCommodity> onlineShoppingCommodityList = onlineShoppingCommodityDao.listItems();
            resultMap.put("itemList", onlineShoppingCommodityList);
            return "list_items";
    }

    @GetMapping("/commodities/{sellerId")
    public String GetCommoditiesForSeller(@PathVariable long sellerId, Map<String, Object> resultMap) {
        try(Entry entry = SphU.entry("ListItemRule", EntryType.IN, 1, sellerId)) {
            List<OnlineShoppingCommodity> onlineShoppingCommodityList = onlineShoppingCommodityDao.selectByUserId(sellerId);
            resultMap.put("itemList", onlineShoppingCommodityList);
            return "list_items";
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @GetMapping("/item/{commodityId}")
    public String getItemById(@PathVariable long commodityId,
                              Map<String, Object> resultMap) {
        OnlineShoppingCommodity commodity = onlineShoppingCommodityDao.selectByCommodityId(commodityId);
        resultMap.put("commodity", commodity);
        return "item_detail";
    }

    @GetMapping("/searchAction")
    public String handleFuzzySearch(@RequestParam("keyword") String keyword, Map<String, Object> resultMap) throws IOException {
        List<OnlineShoppingCommodity> result = esService.searchCommodity(keyword, 0, 20);
        resultMap.put("itemList", result);
        return "list_items";
    }

    @PostConstruct
    public void CommodityControllerFlow() {
        // search QPS 100
        // ListAPI QPS 500
        List<FlowRule> rules = new ArrayList<>();
        FlowRule rule = new FlowRule();
        rule.setResource("ListItemRule");
        rule.setGrade(RuleConstant.FLOW_GRADE_QPS);
        rule.setCount(1);
        rules.add(rule);

        FlowRuleManager.loadRules(rules);
    }

}
