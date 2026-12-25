/* 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/
 * 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
package cn.zhuatech.aiproductionscheduler.operations;

import java.util.*;
import java.time.LocalDate;
import java.math.BigDecimal;

/** 两期独立核算。缺席不等于已处置，指标变化不等于规则状态变化。 */
final class ReviewDelta {
  private static final Map<String,Integer> LEVEL = Map.of("HOLD", 2, "REVIEW", 1, "PASS", 0);

  private ReviewDelta() {}

  /** 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
  private static List<Map<String, String>> changedInputs(
      List<Map<String, Object>> contract,
      Map<String, Object> prior,
      Map<String, Object> current) {
    if (prior == null || current == null) return List.of();
    var changed = new ArrayList<Map<String, String>>();
    for (var field : contract) {
      String key = field.get("key").toString();
      if ("ID".equals(field.get("type"))) continue;
      Object original = prior.get(key);
      Object latest = current.get(key);
      if (Objects.equals(original, latest)) continue;
      String left = original.toString();
      String right = latest.toString();
      String difference = "";
      if (original instanceof BigDecimal old && latest instanceof BigDecimal now) {
        if (old.compareTo(now) == 0) continue;
        left = old.stripTrailingZeros().toPlainString();
        right = now.stripTrailingZeros().toPlainString();
        difference = now.subtract(old).stripTrailingZeros().toPlainString();
      }
      changed.add(Map.of("key", key, "label", field.get("label").toString(),
          "before", left, "after", right, "delta", difference));
    }
    return changed;
  }

  private static Map<String,Map<?,?>> index(Map<String,Object> result) {
    Map<String,Map<?,?>> rows = new TreeMap<>();
    for (Object item : (List<?>) result.get("results")) {
      Map<?,?> row = (Map<?,?>) item;
      rows.put(row.get("id").toString().toLowerCase(Locale.ROOT), row);
    }
    return rows;
  }

  /** 仅接收两批原始输入，拒绝客户端直接指定的核算结论。 */
  @SuppressWarnings("unchecked")
  static Map<String,Object> review(OperationsReviewService service, String raw) {
    var request = OpsInput.parse(raw);
    OpsInput.keys(request, List.of("baseline","current"));
    if (!(request.get("baseline") instanceof Map<?,?> a)
        || !(request.get("current") instanceof Map<?,?> b))
      throw new IllegalArgumentException("基线和本期须为完整批次");
    var priorInputs = new HashMap<String, Map<String, Object>>();
    var currentInputs = new HashMap<String, Map<String, Object>>();
    var before = index(service.execute((Map<String,Object>)a, priorInputs));
    var after = index(service.execute((Map<String,Object>)b, currentInputs));
    var contract = (List<Map<String, Object>>) service.schema().get("fields");
    if (LocalDate.parse((String)b.get("asOf")).isBefore(LocalDate.parse((String)a.get("asOf"))))
      throw new IllegalArgumentException("本期核对日期不得早于基线");
    var ids = new TreeSet<>(before.keySet());
    ids.addAll(after.keySet());
    var changes = new ArrayList<Map<String,Object>>();
    var summary = new LinkedHashMap<String,Integer>();
    for (String k : List.of("新增","恶化","持续异常","改善","指标变化","未变化","本期缺失"))
      summary.put(k,0);
    for (String id : ids) {
      var old = before.get(id);
      var now = after.get(id);
      String from = old == null ? "" : old.get("decision").toString();
      String to = now == null ? "" : now.get("decision").toString();
      var fields = new ArrayList<Map<String,String>>();
      for (var column : (List<Map<String,Object>>)service.schema().get("columns")) {
        String key = column.get("key").toString();
        String left = old == null ? "" : Objects.toString(old.get(key),"");
        String right = now == null ? "" : Objects.toString(now.get(key),"");
        String delta = "";
        if (old != null && now != null && left.matches("-?[0-9]+([.][0-9]+)?")
            && right.matches("-?[0-9]+([.][0-9]+)?")) {
          BigDecimal diff = new BigDecimal(right).subtract(new BigDecimal(left));
          if (diff.signum()==0) continue;
          delta = diff.stripTrailingZeros().toPlainString();
        } else if (left.equals(right)) continue;
        fields.add(Map.of("key",key,"label",column.get("label").toString(),
            "before",left,"after",right,"delta",delta));
      }
      String group = old==null ? "新增" : now==null ? "本期缺失" :
          LEVEL.get(to)>LEVEL.get(from) ? "恶化" : LEVEL.get(to)<LEVEL.get(from) ? "改善" :
          !to.equals("PASS") ? "持续异常" : fields.isEmpty() ? "未变化" : "指标变化";
      summary.merge(group,1,Integer::sum);
      var inputs = changedInputs(contract, priorInputs.get(id), currentInputs.get(id));
      String inputState = old == null ? "新增" : now == null ? "缺失"
          : inputs.isEmpty() ? "输入相同" : "输入调整";
      changes.add(Map.of("inputChanges", inputs, "inputState", inputState, "id",(now==null?old:now).get("id"),"from",from,"to",to,
          "group",group,"fields",fields,"reason",now==null?"本期未上报，需核实范围":now.get("reason")));
    }
    return Map.of("baselineDate",a.get("asOf"),"currentDate",b.get("asOf"),
        "counts",summary,"changes",changes,"automaticWrite",false);
  }
}
