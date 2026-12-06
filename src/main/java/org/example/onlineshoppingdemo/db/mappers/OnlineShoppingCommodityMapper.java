package org.example.onlineshoppingdemo.db.mappers;

import org.example.onlineshoppingdemo.db.po.OnlineShoppingCommodity;

import java.util.List;

public interface OnlineShoppingCommodityMapper {
    int deleteByPrimaryKey(Long commodityId);

    int insert(OnlineShoppingCommodity record);

    int insertSelective(OnlineShoppingCommodity record);

    OnlineShoppingCommodity selectByPrimaryKey(Long commodityId);

    int updateByPrimaryKeySelective(OnlineShoppingCommodity record);

    int updateByPrimaryKey(OnlineShoppingCommodity record);

    List<OnlineShoppingCommodity> queryCommoditiesByUserId(Long userId);

    List<OnlineShoppingCommodity> listCommodities();

    boolean deductStock(long commodityId);

    boolean revertStock(Long commodityId);
}