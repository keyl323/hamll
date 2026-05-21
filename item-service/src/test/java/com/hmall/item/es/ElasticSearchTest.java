package com.hmall.item.es;

import cn.hutool.json.JSONUtil;
import com.hmall.item.domain.po.ItemDoc;
import org.apache.http.HttpHost;
import org.elasticsearch.action.search.SearchRequest;
import org.elasticsearch.action.search.SearchResponse;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestHighLevelClient;
import org.elasticsearch.index.query.QueryBuilders;
import org.elasticsearch.search.SearchHit;
import org.elasticsearch.search.SearchHits;
import org.elasticsearch.search.aggregations.AggregationBuilders;
import org.elasticsearch.search.aggregations.Aggregations;
import org.elasticsearch.search.aggregations.bucket.terms.Terms;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightBuilder;
import org.elasticsearch.search.fetch.subphase.highlight.HighlightField;
import org.elasticsearch.search.sort.SortOrder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;
import java.util.Map;

//@SpringBootTest(properties = "spring.profiles.active=local")
public class ElasticSearchTest {

    private RestHighLevelClient client;

    @Test
    void testmatchAll() throws IOException {
        //创建request对象
        SearchRequest request = new SearchRequest("items");
        //配置request参数
         request.source().query(QueryBuilders.matchAllQuery());
        //发送请求
        SearchResponse response = client.search(request, RequestOptions.DEFAULT);
        //解析结果
        SearchHits searchHits = response.getHits();
        //总条数
        long total = searchHits.getTotalHits().value;
        System.out.println("total = " + total);
        //命中的数据
        SearchHit[] hits = searchHits.getHits();
        for (SearchHit hit : hits) {
            //获取source结果
            String json = hit.getSourceAsString();
            ItemDoc doc = JSONUtil.toBean(json, ItemDoc.class);
            System.out.println("doc = " + doc);
        }

    }

    /**
     * @throws IOException
     *///搜素关键字为脱脂牛奶
    //品牌必须为德亚
    //价格必须低于300
    @Test
    void testSearch() throws IOException {
        SearchRequest request = new SearchRequest("items");
        request.source().query(QueryBuilders
                .boolQuery()
                .must(QueryBuilders.matchQuery("name","脱脂牛奶"))
                .filter(QueryBuilders.termQuery("brand","德亚"))
                .filter(QueryBuilders.rangeQuery("price").lt(30000))
        );

        SearchResponse response = client.search(request, RequestOptions.DEFAULT);
        SearchHits searchHits = response.getHits();
        long value = searchHits.getTotalHits().value;
        System.out.println("value = " + value);
        SearchHit[] hits = searchHits.getHits();
        for (SearchHit hit : hits) {
            String json = hit.getSourceAsString();
            ItemDoc doc = JSONUtil.toBean(json, ItemDoc.class);
            System.out.println("doc = " + doc);
        }

    }


    @Test
    void testSortAndPage() throws IOException {
        //模拟前端传递的分页参数
        int pageNo = 1, pageSize = 10;
        //创建request对象
        SearchRequest request = new SearchRequest("items");
        //query条件
        request.source().query(QueryBuilders.matchAllQuery())
                .from((pageNo - 1) * pageSize)
                .size(pageSize)
                .sort("sold", SortOrder.DESC)
                .sort("price", SortOrder.ASC);
        //发送请求
        SearchResponse response = client.search(request, RequestOptions.DEFAULT);
        SearchHits responseHits = response.getHits();
        //得到的总条数
        long value = responseHits.getTotalHits().value;
        System.out.println("value = " + value);
        //具体数据
        SearchHit[] hits = responseHits.getHits();
        for (SearchHit hit : hits) {
            String json = hit.getSourceAsString();
            ItemDoc doc = JSONUtil.toBean(json, ItemDoc.class);
            System.out.println("doc = " + doc);
        }
    }

    @Test
    void testHighLight() throws IOException {
        SearchRequest request = new SearchRequest("items");
        request.source().query(QueryBuilders.matchQuery("name","脱脂牛奶"))
                .highlighter(new HighlightBuilder().field("name"));

        SearchResponse searchResponse = client.search(request, RequestOptions.DEFAULT);
        SearchHits responseHits = searchResponse.getHits();
        long value = responseHits.getTotalHits().value;
        System.out.println("value = " + value);
        SearchHit[] hits = responseHits.getHits();
        for (SearchHit hit : hits) {
            String json = hit.getSourceAsString();
            ItemDoc item = JSONUtil.toBean(json, ItemDoc.class);
            //获取高亮结果
            Map<String, HighlightField> highlightFields = hit.getHighlightFields();
            if (!highlightFields.isEmpty() && highlightFields != null) {
                HighlightField  hf = highlightFields.get("name");
                if (hf != null ) {
                    String hfName = hf.getFragments()[0].string();
                    item.setName(hfName);
                }
                System.out.println("item = " + item);
            }
        }

    }

    @Test
    void testAgg() throws IOException {
        SearchRequest request = new SearchRequest("items");

        request.source().size(0);
        //聚合条件
        String brandAggName = "brandAgg";
        request.source().aggregation(AggregationBuilders.terms(brandAggName).field("brand").size(10));

        SearchResponse response = client.search(request, RequestOptions.DEFAULT);
        //解析结果
        Aggregations aggregations = response.getAggregations();
        //根据聚合名称获取对应的聚合
        Terms brandTerms = aggregations.get(brandAggName);
        List<? extends Terms.Bucket> buckets = brandTerms.getBuckets();
        for (Terms.Bucket bucket : buckets) {
            System.out.println("brand " + bucket.getKeyAsString());
            System.out.println("count " + bucket.getDocCount());
        }
    }

    @BeforeEach
    void setUp() {
        client =new RestHighLevelClient(RestClient.builder(
                HttpHost.create("http://192.168.88.130:9200")
        ));
    }

    @AfterEach
    void tearDown() throws IOException {
        if (client != null) {
            client.close();
        }
    }


}
