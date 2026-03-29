package com.echozoo.aiservice.ai.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.util.function.Function;

/**
 * 订单查询工具
 * @author dujf
 */
@Component
public class OrderTool implements Function<OrderTool.OrderRequest, String> {

    @Override
    @Tool(name = "queryOrder")  // <-- 必须加这个注解
    public String apply(OrderRequest request) {
        // TODO: 实现订单查询逻辑
        return "订单号：" + request.orderId() + "，状态：已发货";
    }

    public record OrderRequest(String orderId) {
    }
}
