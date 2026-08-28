package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.entity.Log;
import com.example.oldcaresys.service.LogService;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/v1/log")
public class LogApi {

    private final LogService logService;


    @Autowired
    public LogApi(LogService logService) {
        this.logService = logService;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    public JsonResult<PageInfo<Log>> list(@RequestBody(required = false) Log query,
                                          @RequestParam(defaultValue = "1") int pageNum,
                                          @RequestParam(defaultValue = "10") int pageSize) {
        return JsonResult.ok(logService.selectList(query, pageNum, pageSize));
    }



    @GetMapping("{id}")
    public JsonResult<Log> detail(@PathVariable Long id) {
        Log log = logService.selectById(id);
        if (log == null) {
            throw new BizException("日志不存在", 404);
        }
        return JsonResult.ok(log);
    }

    @PostMapping("update")
    public JsonResult<Boolean> update(@RequestBody Log log) {
        boolean ok = logService.update(log);
        if (!ok) {
            throw new BizException("修改失败");
        }
        return JsonResult.ok(true);
    }

    @PostMapping("delete")
    public JsonResult<Boolean> delete(@RequestBody Log log) {
        boolean ok = logService.deleteById(log.getId());
        if (!ok) {
            throw new BizException("删除失败");
        }
        return JsonResult.ok(true);
    }
}
