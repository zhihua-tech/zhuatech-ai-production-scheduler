/* Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
package cn.zhuatech.aiproductionscheduler;

import cn.zhuatech.aiproductionscheduler.service.DispatchService;
import cn.zhuatech.aiproductionscheduler.service.ShiftPlanner;
import cn.zhuatech.aiproductionscheduler.service.ShiftPlanner.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;
import tools.jackson.databind.ObjectMapper;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.junit.jupiter.api.Assertions.*;
import static java.time.temporal.ChronoUnit.MINUTES;

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@SpringBootTest
@AutoConfigureMockMvc
class ShiftPlannerTests {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ShiftPlanner planner;

    private final LocalDateTime base=LocalDateTime.of(2027,1,6,8,0);
    private final Resource x=new Resource("X",base,base.plusHours(8),15,"A");
    private final String uri="/api/domain/plans";

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private Order job(String no,String family,int minutes,int priority,int ready,int due,String after){
        return new Order(no,family,minutes,priority,base.plusMinutes(ready),base.plusMinutes(due),List.of("X"),after);
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private Scenario input(List<Order> rows){
        return new Scenario(List.of(x),rows,List.of(),List.of(),"PRIORITY");
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void refusesInterferenceWithFrozenRuns(){
        var early=job("O1","B",85,10,0,120,null);
        var frozen=job("P","A",180,20,120,300,null);
        var plan=new Scenario(List.of(x),List.of(early,frozen),List.of(),List.of(new Pin("P","X",base.plusHours(2))),"PRIORITY");
        var answer=planner.run(plan);
        assertEquals(base.plusHours(2),answer.assignments().getFirst().start());
        assertTrue(answer.assignments().getFirst().frozen());
        assertEquals(base.plusMinutes(315),answer.assignments().getLast().start());
        assertEquals(15,answer.setupMinutes());
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void maintenanceAndPrecedenceAlsoConstrainSetup(){
        var orders=List.of(job("B","B",40,100,60,175,"A"),job("A","A",120,1,0,120,null));
        var scenario=new Scenario(List.of(x),orders,
            List.of(new Block("X",base.plusHours(2),base.plusMinutes(145),"点检")),List.of(),"PRIORITY");
        var answer=planner.run(scenario);
        assertEquals("A",answer.assignments().getFirst().number());
        assertEquals(base.plusMinutes(145),answer.assignments().getLast().setupAt());
        assertEquals(base.plusMinutes(160),answer.assignments().getLast().start());
        assertEquals(25,answer.delayMinutes());
        assertEquals(25,answer.loads().getFirst().maintenance());
        assertEquals(280,answer.loads().getFirst().free());
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void cycleDoesNotCreateAFalseSolution(){
        assertThrows(IllegalArgumentException.class,()->planner.run(input(List.of(
            job("A","F",50,3,0,60,"B"),job("B","F",50,4,0,90,"A")))));
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void distinguishesReadinessFromShortageAndDependency(){
        var result=planner.run(input(List.of(job("A","A",490,10,0,570,null),
                job("B","A",60,5,0,200,"A"),job("C","A",60,1,490,600,null))));
        assertEquals(10,result.skipped().getFirst().missingMinutes());
        assertTrue(result.skipped().get(1).reason().contains("A"));
        assertTrue(result.skipped().get(2).reason().contains("齐套"));
    }
/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void scheduledIntervalsAlwaysFitAndTotalsBalance(){
        var rng=new Random(42063);
        for(int round=0;round<100;round++){
            var work=new ArrayList<Order>();
            for(int i=0;i<26;i++)work.add(job("N"+i,i%3==0?"B":"A",1+rng.nextInt(94),1+rng.nextInt(100),
                rng.nextInt(360),240+rng.nextInt(350),null));
            var input=new Scenario(List.of(x),work,List.of(new Block("X",base.plusMinutes(181),base.plusMinutes(213),"换班")),
                 List.of(),round%2==0?"DUE":"PRIORITY");
            var report=planner.run(input);
            assertEquals(report,planner.run(input));
            assertEquals(26,report.assignments().size()+report.skipped().size());
            LocalDateTime previous=base;
            String last="A";
            for(var row:report.assignments()){
                var job=work.stream().filter(k->k.number().equals(row.number())).findFirst().orElseThrow();
                assertFalse(row.setupAt().isBefore(job.ready())||row.setupAt().isBefore(previous));
                assertFalse(row.end().isAfter(x.end()));
                assertTrue(!row.end().isAfter(base.plusMinutes(181))||!row.setupAt().isBefore(base.plusMinutes(213)));
                assertEquals(job.minutes(),MINUTES.between(row.start(),row.end()));
                assertTrue(row.setupMinutes()>=(last.equals(row.family())?0:15));
                last=row.family();previous=row.end();
            }
            var load=report.loads().getFirst();
            assertEquals(load.open(),load.free()+load.process()+load.setup());
            assertEquals(480,load.open()+load.maintenance());
        }
    }

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private String send(String user,String suffix,Object data,int code)throws Exception{
        var req=(data==null?get(uri+suffix):post(uri+suffix)
            .contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(data)));
        if(!user.isEmpty())req.with(httpBasic(user,user+"123"));
        var response=mvc.perform(req).andReturn().getResponse();
        assertEquals(code,response.getStatus(),suffix+" "+response.getContentAsString().substring(0,Math.min(120,response.getContentAsString().length())));
        if(code!=200)return "";
        return json.readTree(response.getContentAsString()).get("data").toString();
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void publicationRequiresAcknowledgementAndNeverChangesAnOlderVersion()throws Exception{
        String version=send("operator","",null,200);
        var list=json.readTree(version).get("versions");
        long baseId=list.size()==0?0:list.get(0).get("id").asLong();
        var plan=input(List.of(job("C1","B",120,100,60,120,null)));
        var form=new DispatchService.Request("涂装线排程","插单复排",baseId,plan,true);
        send("","/preview",plan,401);
        send("operator","/preview",plan,200);
        send("operator","",form,403);
        send("admin","",new DispatchService.Request("无签认","延期",baseId,plan,false),400);
        send("admin","",new DispatchService.Request("超产能","试排",baseId,input(List.of(job("XX","B",700,10,0,60,null))),true),400);
        String first=send("admin","",form,200);
        var id=json.readTree(first).get("meta").get("id").asLong();
        send("admin","",form,409);
        String actual=send("operator","/"+id,null,200);
        assertEquals("C1",json.readTree(actual).get("plan").get("result").get("assignments").get(0).get("number").asText());
        assertEquals(id,json.readTree(send("operator","",null,200)).get("versions").get(0).get("id").asLong());
    }


    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void insertingBeforeMaintenanceCannotStealSetupFromNextProductionRun(){
        var frozen=job("F","A",230,20,0,480,null);
        var other=job("J","B",60,20,0,480,null);
        var input=new Scenario(List.of(x),List.of(other,frozen),List.of(
                new Block("X",base.plusMinutes(180),base.plusMinutes(200),"保养")),
                List.of(new Pin("F","X",base.plusMinutes(200))),"PRIORITY");
        var result=planner.run(input);
        assertEquals(1,result.assignments().size());
        assertEquals("F",result.assignments().get(0).number());
        assertEquals("J",result.skipped().get(0).number());
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @Test void oneReleaseWinsWhenDispatchersShareAnOldVersion() throws Exception {
        var rows=json.readTree(send("operator","",null,200)).get("versions");
        long previous=rows.size()==0?0:rows.get(0).get("id").asLong();
        var input=input(List.of(job("PRINT","A",35,55,0,64,null)));
        var barrier=new java.util.concurrent.CyclicBarrier(3);
        try(var executor=java.util.concurrent.Executors.newFixedThreadPool(3)){
            List<java.util.concurrent.Future<Integer>> reports=new ArrayList<>();
            for(int i=0;i<3;i++){
                String name="SHIFT-"+i;
                reports.add(executor.submit(()->{
                    String payload=json.writeValueAsString(new DispatchService.Request(name,"设备保养调整",previous,input,false));
                    barrier.await(8,java.util.concurrent.TimeUnit.SECONDS);
                    return mvc.perform(post(uri).with(httpBasic("admin","admin123"))
                        .contentType(MediaType.APPLICATION_JSON).content(payload)).andReturn().getResponse().getStatus();
                }));
            }
            var codes=new ArrayList<Integer>();
            for(var report:reports)codes.add(report.get(25,java.util.concurrent.TimeUnit.SECONDS));
            Collections.sort(codes);
            assertEquals(List.of(200,409,409),codes);
        }
    }
}
