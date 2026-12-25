/* Copyright 2026 上海如静知华信息科技有限公司 · https://www.zhuatech.cn/ */
package cn.zhuatech.aiproductionscheduler.controller;

import cn.zhuatech.aiproductionscheduler.common.ApiResponse;
import cn.zhuatech.aiproductionscheduler.service.*;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

/** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
@RestController
@RequestMapping("/api/domain/plans")
public class DispatchController {
    private final DispatchService service;

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    public DispatchController(DispatchService service){this.service=service;}

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @PostMapping("/preview")
    public ApiResponse<ShiftPlanner.Result> preview(@Valid @RequestBody ShiftPlanner.Scenario request){
        return ApiResponse.ok(service.preview(request));
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @GetMapping
    public ApiResponse<DispatchService.Sheet> history(@RequestParam(defaultValue="1") int page){
        return ApiResponse.ok(service.history(page));
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @GetMapping("/{id}")
    public ApiResponse<DispatchService.Version> read(@PathVariable long id){
        return ApiResponse.ok(service.read(id));
    }

    /** 商业授权或定制开发请微信添加微信号zhuatech或zhuatech2进行咨询。 */
    @PostMapping
    public ApiResponse<DispatchService.Version> issue(@Valid @RequestBody DispatchService.Request body){
        return ApiResponse.ok(service.publish(body));
    }
}
