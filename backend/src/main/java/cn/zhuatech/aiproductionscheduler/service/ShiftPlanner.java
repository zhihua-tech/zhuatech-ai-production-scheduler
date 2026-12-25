/* Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
package cn.zhuatech.aiproductionscheduler.service;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;
import static java.time.temporal.ChronoUnit.MINUTES;

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@Service
public class ShiftPlanner {
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Resource(@NotBlank @Size(max=32) String code,@NotNull LocalDateTime start,
          @NotNull LocalDateTime end,@Min(0) @Max(1440) int changeover,@Size(max=32) String initialFamily){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Order(@NotBlank @Size(max=40) String number,@NotBlank @Size(max=32) String family,
          @Min(1) @Max(10080) int minutes,@Min(1) @Max(100) int priority,
          @NotNull LocalDateTime ready,@NotNull LocalDateTime due,
          @NotEmpty @Size(max=16) List<@NotBlank @Size(max=32) String> machines,
          @Size(max=40) String predecessor){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Block(@NotBlank String machine,@NotNull LocalDateTime start,
          @NotNull LocalDateTime end,@NotBlank @Size(max=80) String note){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Pin(@NotBlank String number,@NotBlank String machine,@NotNull LocalDateTime start){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Scenario(@NotEmpty @Size(max=48) List<@NotNull @Valid Resource> resources,
          @NotEmpty @Size(max=250) List<@NotNull @Valid Order> orders,
          @NotNull @Size(max=256) List<@NotNull @Valid Block> breaks,
          @NotNull @Size(max=250) List<@NotNull @Valid Pin> pins,
          @NotBlank @Pattern(regexp="PRIORITY|DUE") String policy){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Assignment(String number,String machine,String family,LocalDateTime setupAt,LocalDateTime start,
          LocalDateTime end,int setupMinutes,int minutes,LocalDateTime due,long delay,boolean frozen){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Omission(String number,String reason,long missingMinutes){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Load(String machine,long open,long maintenance,long process,long setup,long free,long longestGap,int utilization){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public record Result(List<Assignment> assignments,List<Omission> skipped,List<Load> loads,long lateOrders,long delayMinutes,long setupMinutes){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private record Segment(LocalDateTime from,LocalDateTime to,String family,Assignment work){}
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private record Option(Resource line,LocalDateTime from,LocalDateTime start,LocalDateTime finish,int setup){}

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private static class Calendar {
        final Resource line;
        final List<Segment> busy=new ArrayList<>();

        /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
        Calendar(Resource line) {this.line=line;}

        /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
        void insert(Segment segment){
            int at=Collections.binarySearch(busy,segment,Comparator.comparing(Segment::from));
            if(at>=0)throw new IllegalArgumentException("时段重复："+line.code());
            at=-at-1;
            if(at>0&&busy.get(at-1).to().isAfter(segment.from())||
               at<busy.size()&&busy.get(at).from().isBefore(segment.to()))
                throw new IllegalArgumentException("停机或冻结时段冲突："+line.code());
            busy.add(at,segment);
        }

        /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
        int setup(String before,String after){
            return before==null||before.isBlank()||before.equals(after)?0:line.changeover();
        }

        /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
        Option suggest(Order job,LocalDateTime release,LocalDateTime fixed,long[] maxLength) {
            LocalDateTime cursor=line.start();
            String prior=line.initialFamily();
            for(int i=0;i<=busy.size();i++){
                Segment next=i<busy.size()?busy.get(i):null;
                LocalDateTime stop=next==null?line.end():next.from();
                int extra=setup(prior,job.family());
                LocalDateTime canBegin=later(cursor,release);
                LocalDateTime start=fixed!=null?fixed:canBegin.plusMinutes(extra);
                LocalDateTime workStart=start.minusMinutes(extra);
                LocalDateTime finish=start.plusMinutes(job.minutes());
                // A new neighbour must not consume the changeover reserved for an existing job.
                // Maintenance does not change the loaded tool, so find the next production job.
                int successor=i;
                while(successor<busy.size()&&busy.get(successor).work()==null)successor++;
                boolean preservesNext=successor==busy.size()||
                        setup(job.family(),busy.get(successor).family())<=busy.get(successor).work().setupMinutes();
                if(preservesNext&&!canBegin.isAfter(stop)){
                    maxLength[0]=Math.max(maxLength[0],MINUTES.between(canBegin,stop)-extra);
                    if(!workStart.isBefore(canBegin)&&!finish.isAfter(stop)){
                        return new Option(line,workStart,start,finish,extra);
                    }
                }
                if(next==null||fixed!=null&&stop.isAfter(fixed))break;
                cursor=next.to();
                if(next.work()!=null)prior=next.family();
            }
            return null;
        }

        /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
        Load utilization(){
            long planned=0,setup=0,down=0,max=0;
            LocalDateTime cursor=line.start();
            for(var row:busy){
                max=Math.max(max,MINUTES.between(cursor,row.from()));
                if(row.work()==null)down+=MINUTES.between(row.from(),row.to());
                else{
                    planned+=row.work().minutes();
                    setup+=row.work().setupMinutes();
                }
                cursor=row.to();
            }
            max=Math.max(max,MINUTES.between(cursor,line.end()));
            long available=MINUTES.between(line.start(),line.end())-down;
            return new Load(line.code(),available,down,planned,setup,available-planned-setup,max,
                    available==0?0:(int)Math.round((planned+setup)*100d/available));
        }
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private static LocalDateTime later(LocalDateTime a,LocalDateTime b){return a.isAfter(b)?a:b;}

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private void stamp(LocalDateTime x){
        if(x.getYear()<2000||x.getYear()>2100||x.getSecond()!=0||x.getNano()!=0)
            throw new IllegalArgumentException("请使用 2000—2100 年，时间精确到分钟");
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private String id(String x) {
        if(x==null || x.isBlank() || !x.equals(x.strip()) || x.codePoints().anyMatch(Character::isISOControl))
            throw new IllegalArgumentException("编号或产品族为空、包含控制符或首尾空格");
        return x;
    }
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private Map<String,Calendar> initialize(Scenario input){
        var machines=new TreeMap<String,Calendar>();
        for(var center:input.resources()){
            stamp(center.start());
            stamp(center.end());
            if(!center.start().isBefore(center.end())||MINUTES.between(center.start(),center.end())>31*1440)
                throw new IllegalArgumentException("机台窗口须大于零且不超过 31 天");
            if(machines.putIfAbsent(id(center.code()),new Calendar(center))!=null)
                throw new IllegalArgumentException("机台编号重复："+center.code());
        }
        for(var pause:input.breaks()){
            stamp(pause.start());
            stamp(pause.end());
            var slot=machines.get(pause.machine());
            if(slot==null||!pause.start().isBefore(pause.end())||pause.start().isBefore(slot.line.start())||
                 pause.end().isAfter(slot.line.end()))throw new IllegalArgumentException("请核对停机机台及起止时间："+pause.machine());
            slot.insert(new Segment(pause.start(),pause.end(),null,null));
        }
        return machines;
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private Map<String,Order> validate(Scenario input,Set<String> codes){
        var orders=new TreeMap<String,Order>();
        for(var order:input.orders()){
            if(orders.putIfAbsent(id(order.number()),order)!=null)throw new IllegalArgumentException("工单重复："+order.number());
            stamp(order.ready());
            stamp(order.due());
            id(order.family());
            if(!codes.containsAll(order.machines())||new HashSet<>(order.machines()).size()!=order.machines().size())
                throw new IllegalArgumentException("候选机台不存在或重复："+order.number());
        }
        for(var job:orders.values()){
            Set<String> path=new LinkedHashSet<>();
            var node=job;
            while(node.predecessor()!=null&&!node.predecessor().isBlank()){
                if(!path.add(node.number()))throw new IllegalArgumentException("工序依赖成环："+String.join(" → ",path));
                node=orders.get(node.predecessor());
                if(node==null)throw new IllegalArgumentException("找不到前置工单："+job.number());
            }
        }
        return orders;
    }
    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    private Assignment put(Order job,Calendar board,Option slot,boolean pin){
        var line=new Assignment(job.number(),board.line.code(),job.family(),slot.from(),slot.start(),slot.finish(),
                slot.setup(),job.minutes(),job.due(),Math.max(0,MINUTES.between(job.due(),slot.finish())),pin);
        board.insert(new Segment(line.setupAt(),line.end(),line.family(),line));
        return line;
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public Result run(Scenario input){
        var boards=initialize(input);
        var jobs=validate(input,boards.keySet());
        var planned=new LinkedHashMap<String,Assignment>();
        var missing=new ArrayList<Omission>();
        for(var pin:input.pins().stream().sorted(Comparator.comparing(Pin::start).thenComparing(Pin::number)).toList()){
            var job=jobs.get(pin.number());
            stamp(pin.start());
            if(job==null||planned.containsKey(pin.number())||!job.machines().contains(pin.machine()))
                throw new IllegalArgumentException("冻结单不存在、重复或机台不可用："+pin.number());
            LocalDateTime ready=job.ready();
            if(job.predecessor()!=null&&!job.predecessor().isBlank()){
                var prev=planned.get(job.predecessor());
                if(prev==null)throw new IllegalArgumentException("冻结工单须先固定前置工序："+job.predecessor());
                ready=later(ready,prev.end());
            }
            var machine=boards.get(pin.machine());
            var option=machine.suggest(job,ready,pin.start(),new long[1]);
            if(option==null)throw new IllegalArgumentException("冻结单违反开工、停机或换型限制："+pin.number());
            planned.put(job.number(),put(job,machine,option,true));
        }
        var preference=Comparator.comparingInt(Order::priority).reversed();
        var byDate=Comparator.comparing(Order::due);
        var ranking=("DUE".equals(input.policy())?byDate.thenComparing(preference):preference.thenComparing(byDate))
            .thenComparing(Order::number);
        var remaining=new TreeMap<>(jobs);
        planned.keySet().forEach(remaining::remove);
        var byFinish=Comparator.comparing(Option::finish).thenComparingInt(Option::setup).thenComparing(x->x.line().code());
        while(!remaining.isEmpty()){
            Order job=remaining.values().stream().filter(j->!remaining.containsKey(Objects.toString(j.predecessor(),"")))
                .min(ranking).orElseThrow();
            remaining.remove(job.number());
            LocalDateTime ready=job.ready();
            if(job.predecessor()!=null&&!job.predecessor().isBlank()){
                Assignment prior=planned.get(job.predecessor());
                if(prior==null){
                    missing.add(new Omission(job.number(),"前置工单未排入："+job.predecessor(),0));
                    continue;
                }
                ready=later(prior.end(),ready);
            }
            long[] max={0};
            Option best=null;
            boolean starts=false;
            for(String code:job.machines()){
                var calendar=boards.get(code);
                if(ready.isBefore(calendar.line.end()))starts=true;
                var candidate=calendar.suggest(job,ready,null,max);
                if(candidate!=null&&(best==null||byFinish.compare(candidate,best)<0))best=candidate;
            }
            if(best==null){
                missing.add(new Omission(job.number(),starts?"连续可用时间不足或换型冲突":"齐套或前序完成时间已超班次",
                    Math.max(0,job.minutes()-max[0])));
            }else planned.put(job.number(),put(job,boards.get(best.line().code()),best,false));
        }
        var timeline=planned.values().stream().sorted(Comparator.comparing(Assignment::setupAt)
            .thenComparing(Assignment::machine)).toList();
        return new Result(timeline,List.copyOf(missing),boards.values().stream().map(Calendar::utilization).toList(),
                timeline.stream().filter(x->x.delay()>0).count(),timeline.stream().mapToLong(Assignment::delay).sum(),
                timeline.stream().mapToLong(Assignment::setupMinutes).sum());
    }
}
