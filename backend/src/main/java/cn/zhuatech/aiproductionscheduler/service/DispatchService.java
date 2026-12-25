/* Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
package cn.zhuatech.aiproductionscheduler.service;

import cn.zhuatech.aiproductionscheduler.model.PlanRun;
import cn.zhuatech.aiproductionscheduler.model.AuditLog;
import cn.zhuatech.aiproductionscheduler.repository.AuditLogRepository;
import cn.zhuatech.aiproductionscheduler.service.ShiftPlanner.*;
import jakarta.persistence.EntityManager;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.ObjectMapper;

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@Service
@Transactional(readOnly=true)
public class DispatchService {
    private final EntityManager manager;
    private final ObjectMapper mapper;
    private final ShiftPlanner planner;
    private final AuditLogRepository audit;
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public DispatchService(EntityManager manager,ObjectMapper mapper,ShiftPlanner planner,AuditLogRepository audit){
        this.manager=manager;
        this.mapper=mapper;
        this.planner=planner;
        this.audit=audit;
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Request(@NotBlank @Size(max=80) String label,@NotBlank @Size(max=300) String reason,
                          @PositiveOrZero @NotNull Long baseId,@Valid @NotNull Scenario scenario,boolean acknowledgeLate){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Stored(Scenario scenario,Result result){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Index(long id,long baseId,String label,String issuer,LocalDateTime publishedAt,String reason){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Version(Index meta,Stored plan){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Sheet(List<Index> versions,long count,boolean publisher){}

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private Index index(PlanRun row){
        return new Index(row.getId(),row.getPreviousId(),row.getLabel(),row.getIssuer(),row.getIssuedAt(),row.getRationale());
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public Sheet history(int page){
        if(page<1||page>1000000)throw new IllegalArgumentException("页码错误");
        long count=manager.createQuery("select count(x.id) from PlanRun x",Long.class).getSingleResult();
        var list=manager.createQuery(
            "select new cn.zhuatech.aiproductionscheduler.service.DispatchService$Index(x.id,x.previousId,x.label,x.issuer,x.issuedAt,x.rationale) "+
            "from PlanRun x order by x.id desc",Index.class).setFirstResult((page-1)*20).setMaxResults(20).getResultList();
        var actor=SecurityContextHolder.getContext().getAuthentication();
        return new Sheet(list,count,actor.getAuthorities().stream().anyMatch(r->"ROLE_ADMIN".equals(r.getAuthority())));
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public Version read(long id){
        var row=manager.find(PlanRun.class,id);
        if(row==null)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"计划版本不存在");
        return new Version(index(row),mapper.readValue(row.getPayload(),Stored.class));
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public Result preview(Scenario scenario){return planner.run(scenario);}

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Transactional
    public Version publish(Request bundle){
        var actor=SecurityContextHolder.getContext().getAuthentication();
        if(actor.getAuthorities().stream().noneMatch(r->"ROLE_ADMIN".equals(r.getAuthority())))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,"计划下达需管理员权限");
        long current=Optional.ofNullable(manager.createQuery("select max(id) from PlanRun",Long.class).getSingleResult()).orElse(0L);
        if(current!=bundle.baseId())throw new ResponseStatusException(HttpStatus.CONFLICT,"已有新版本，请核对最新计划后重新试排");
        var chosen=planner.run(bundle.scenario());
        if(!chosen.skipped().isEmpty())throw new IllegalArgumentException("仍有未排入工单，不允许下达");
        if(chosen.lateOrders()>0&&!bundle.acknowledgeLate())throw new IllegalArgumentException("请核对延期清单并确认");
        var state=new Stored(bundle.scenario(),chosen);
        var row=new PlanRun(current,bundle.label().strip(),actor.getName(),bundle.reason().strip(),mapper.writeValueAsString(state));
        try {
            manager.persist(row);
            manager.flush();
        }catch(org.hibernate.exception.ConstraintViolationException ex){
            String name=Objects.toString(ex.getConstraintName(),"").toLowerCase(Locale.ROOT);
            if(!name.contains("uk_plan_previous"))throw ex;
            throw new ResponseStatusException(HttpStatus.CONFLICT,"另一位计划员刚刚下达了更新版本，请重新比对");
        }
        audit.save(new AuditLog("RELEASE","排程下达","PLAN-"+row.getId(),actor.getName(),
            row.getLabel()+" · 基于版本 "+current+" · 工单 "+chosen.assignments().size()+" · 延期 "+chosen.lateOrders()));
        return new Version(index(row),state);
    }
}
