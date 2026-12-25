/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
package cn.zhuatech.aiproductionscheduler.operations;

import static org.junit.jupiter.api.Assertions.*;

import java.net.*;
import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.json.JsonMapper;

/**
 * 真实HTTP认证、核算与错误边界。上海如静知华信息科技有限公司 · https://www.zhuatech.cn/
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OperationsHttpTest {
  @LocalServerPort int port;
  @Autowired OperationsReviewService service;
  private static final String PASSWORD = UUID.randomUUID().toString();

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @DynamicPropertySource
  static void passwords(DynamicPropertyRegistry registry) {
    registry.add("zhuatech.security.operator-password", () -> PASSWORD);
  }

  private final HttpClient client = HttpClient.newHttpClient();
  private final JsonMapper json = new JsonMapper();

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  private String auth() {
    return "Basic "
        + Base64.getEncoder()
            .encodeToString(
                ("operator:" + PASSWORD).getBytes(java.nio.charset.StandardCharsets.UTF_8));
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  private String payload() {
    return json.writeValueAsString(service.schema().get("sample"));
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  private HttpResponse<String> send(String path, String body, String authorization)
      throws Exception {
    var b =
        HttpRequest.newBuilder(
                URI.create("http://127.0.0.1:" + port + "/api/operations-review/" + path))
            .timeout(java.time.Duration.ofSeconds(15))
            .header("Content-Type", "application/json");
    if (authorization != null) b.header("Authorization", authorization);
    if (body == null) b.GET();
    else b.POST(HttpRequest.BodyPublishers.ofString(body));
    return client.send(b.build(), HttpResponse.BodyHandlers.ofString());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void schemaRequiresIdentity() throws Exception {
    assertEquals(401, send("schema", null, null).statusCode());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void evaluationRequiresIdentity() throws Exception {
    assertEquals(401, send("evaluate", payload(), null).statusCode());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void invalidCredentialRejected() throws Exception {
    assertEquals(401, send("evaluate", payload(), "Bearer invalid").statusCode());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void authenticatedSchemaIsCorrect() throws Exception {
    var r = send("schema", null, auth());
    assertEquals(200, r.statusCode(), r.body());
    assertEquals(service.schema().get("title"), json.readTree(r.body()).at("/data/title").asText());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void realEvaluationReturnsComputedDataAndNoStore() throws Exception {
    var r = send("evaluate", payload(), auth());
    assertEquals(200, r.statusCode(), r.body());
    assertEquals(1, json.readTree(r.body()).at("/data/recordCount").asInt());
    assertFalse(json.readTree(r.body()).at("/data/automaticWrite").asBoolean());
    assertTrue(r.headers().firstValue("Cache-Control").orElse("").contains("no-store"));
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void malformedJsonIs400() throws Exception {
    assertEquals(400, send("evaluate", "{bad", auth()).statusCode());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void repeatedKeysAre400() throws Exception {
    var r =
        send(
            "evaluate", "{\"asOf\":\"2026-10-23\",\"asOf\":\"2026-10-23\",\"records\":[]}", auth());
    assertEquals(400, r.statusCode());
    assertTrue(r.body().contains("JSON"));
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void trailingDataIs400() throws Exception {
    assertEquals(400, send("evaluate", payload() + " {}", auth()).statusCode());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void arrayRootIs400() throws Exception {
    assertEquals(400, send("evaluate", "[]", auth()).statusCode());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void missingFieldsAre400() throws Exception {
    assertEquals(
        400, send("evaluate", "{\"asOf\":\"2026-10-23\",\"records\":[{}]}", auth()).statusCode());
  }

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  @Test
  void duplicateIdsRejectWholeBatch() throws Exception {
    var map = OpsInput.parse(payload());
    Object first = ((List<?>) map.get("records")).getFirst();
    map.put("records", List.of(first, first));
    var r = send("evaluate", json.writeValueAsString(map), auth());
    assertEquals(400, r.statusCode());
    assertTrue(r.body().contains("重复"));
  }
@Test
  void authenticatedMovementRecomputesBothBatches() throws Exception {
    var batch = OpsInput.parse(payload());
    var pair = Map.of("baseline", batch, "current", batch);
    String body = json.writeValueAsString(pair);
    assertEquals(401, send("movement", body, null).statusCode());
    var response = send("movement", body, auth());
    assertEquals(200, response.statusCode(), response.body());
    assertTrue(response.headers().firstValue("Cache-Control").orElse("").contains("no-store"));
    var data = (Map<?,?>)json.readValue(response.body(), Map.class).get("data");
    var rows = (List<?>)batch.get("records");
    var changes = (List<?>)data.get("changes");
    assertEquals(rows.size(), changes.size());
    assertEquals(false, data.get("automaticWrite"));
    for (var obj : changes) {
      var change = (Map<?,?>)obj;
      assertEquals(change.get("from"),change.get("to"));
      assertEquals(List.of(),change.get("fields"));
      assertEquals(List.of(), change.get("inputChanges"));
      assertEquals("输入相同", change.get("inputState"));
    }
    var next = OpsInput.parse(payload());
    next.put("records",List.of(Map.of("decision","PASS")));
    assertEquals(400,send("movement",json.writeValueAsString(Map.of("baseline",batch,"current",next)),auth()).statusCode());
    next = OpsInput.parse(payload());
    next.put("asOf","1900-01-01");
    assertEquals(400,send("movement",json.writeValueAsString(Map.of("baseline",batch,"current",next)),auth()).statusCode());
  }

  @Test
  @SuppressWarnings("unchecked")
  void absentRecordsAreNotImprovements() throws Exception {
    var batch = OpsInput.parse(payload());
    var next = OpsInput.parse(payload());
    var row = ((List<Map<String,Object>>)next.get("records")).getFirst();
    row.put("id","NEW-999");
    next.put("records",List.of(row));
    var result = ReviewDelta.review(service,json.writeValueAsString(Map.of("baseline",batch,"current",next)));
    var counts = (Map<?,?>)result.get("counts");
    assertEquals(1,counts.get("新增"));
    assertEquals(((List<?>)batch.get("records")).size(),counts.get("本期缺失"));
    assertEquals(0,counts.get("改善"));
  }

}
