/* Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
package cn.zhuatech.aiproductionscheduler.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@Entity
@Table(name="aips_plan_run",indexes=@Index(name="idx_plan_actor",columnList="issuer,issued_at"),
        uniqueConstraints=@UniqueConstraint(name="uk_plan_previous",columnNames="previous_id"))
public class PlanRun {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="previous_id",nullable=false) private long previousId;
    @Column(length=80,nullable=false) private String label;
    @Column(length=80,nullable=false) private String issuer;
    @Column(name="issued_at",nullable=false) private LocalDateTime issuedAt;
    @Column(length=300,nullable=false) private String rationale;
    @Column(columnDefinition="MEDIUMTEXT",nullable=false) private String payload;

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    protected PlanRun(){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public PlanRun(long previous,String name,String actor,String text,String json){
        previousId=previous;
        label=name;
        issuer=actor;
        rationale=text;
        payload=json;
        issuedAt=LocalDateTime.now(java.time.ZoneId.of("Asia/Shanghai"));
    }
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public Long getId(){return id;}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public long getPreviousId(){return previousId;}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public String getLabel(){return label;}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public String getIssuer(){return issuer;}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public LocalDateTime getIssuedAt(){return issuedAt;}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public String getRationale(){return rationale;}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public String getPayload(){return payload;}
}
