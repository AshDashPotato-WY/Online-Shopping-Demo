package org.example.onlineshoppingdemo.service;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.elasticsearch.action.index.IndexRequest;
import org.elasticsearch.action.index.IndexResponse;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchRequestBuilder;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClientBuilder;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.common.xcontent.XContentType;
import org.elasticsearch.index.query.MultiMatchQueryBuilder;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.builder.SearchSourceBuilder;
import org.example.onlineshoppingdemo.db.po.OnlineShoppingCommodity;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.elasticsearch.index.query.QueryBuilders.multiMatchQuery;

@Service
@Log4j2
public class EsService {
    public static final String COMMODITY_INDEX = "commodity";

    @Resource
    private RestHighLevelClient esClient;

    public int insertCommodity(OnlineShoppingCommodity commodity) throws IOException {
        String jsonString = JSON.toJSONString(commodity);
        IndexRequest request = new IndexRequest(COMMODITY_INDEX)
                .source(jsonString, XContentType.JSON)
                .id(commodity.getCommodityId().toString());
        IndexResponse response = esClient.index(request, RequestOptions.DEFAULT);
        esClient.index(request, RequestOptions.DEFAULT);
        log.info("AddCommodity to ES, commodityId={}", commodity.getCommodityId());
        return response.status().getStatus();
    }

    public List<OnlineShoppingCommodity> searchCommodity(String keyword, int from, int size) throws IOException {
        SearchRequest searchRequest = new SearchRequest(COMMODITY_INDEX);
        List<OnlineShoppingCommodity> res = new ArrayList<>();
        MultiMatchQueryBuilder multiMatchQueryBuilder = multiMatchQuery(keyword, "commodityName", "commodityDesc");
        SearchSourceBuilder searchRequestBuilder = new SearchSourceBuilder();
        searchRequestBuilder.from(from)
                .size(size)
                .query(multiMatchQueryBuilder);
        searchRequest.source(searchRequestBuilder);
        SearchResponse response = esClient.search(searchRequest, RequestOptions.DEFAULT);
        for (SearchHit searchHit : response.getHits()) {
            String sourceAsString = searchHit.getSourceAsString();
            OnlineShoppingCommodity commodity = JSON.parseObject(sourceAsString, OnlineShoppingCommodity.class);
            res.add(commodity);
        }

        return res;
    }
}
