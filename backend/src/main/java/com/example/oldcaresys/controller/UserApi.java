package com.example.oldcaresys.controller;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.JsonResult;
import com.example.oldcaresys.annotation.OperationLog;
import com.example.oldcaresys.entity.DTO.MemberListItemDTO;
import com.example.oldcaresys.entity.DTO.MemberQueryDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.service.MemberManagementService;
import com.example.oldcaresys.util.AudienceUtils;
import com.github.pagehelper.PageInfo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/v1")
public class UserApi {
    private final MemberManagementService memberManagementService;

    @Autowired
    public UserApi(MemberManagementService memberManagementService) {
        this.memberManagementService = memberManagementService;
    }

    @RequestMapping(method = {RequestMethod.GET, RequestMethod.POST})
    public JsonResult<PageInfo<MemberListItemDTO>> select(@RequestBody(required = false) User user,
                                                          @RequestParam(defaultValue = "1") int pageNum,
                                                          @RequestParam(defaultValue = "10") int pageSize){
        MemberQueryDTO query = new MemberQueryDTO();
        if (user != null) {
            query.setId(user.getId());
            query.setPhone(user.getPhone());
            query.setRealName(user.getRealName());
            query.setGender(user.getGender());
            query.setStatus(user.getStatus());
            query.setMemberLevel(user.getMemberLevel());
        }
        return JsonResult.ok(memberManagementService.list(query, pageNum, pageSize, AudienceUtils.get()));
    }


    @OperationLog(value = "更新会员", targetIdEl = "#user.id", logResult = true)
    @PostMapping("update")
    public JsonResult<Boolean> update(@RequestBody User user){
        requireAdmin();
        if (user == null || user.getId() == null) {
            throw new BizException("会员ID不能为空", 400);
        }
        boolean changed = false;
        if (user.getStatus() != null) {
            memberManagementService.updateStatus(user.getId(), user.getStatus(), AudienceUtils.get());
            changed = true;
        }
        if (user.getMemberLevel() != null) {
            memberManagementService.updateLevel(user.getId(), user.getMemberLevel(), AudienceUtils.get());
            changed = true;
        }
        if (!changed) {
            throw new BizException("旧更新接口仅兼容状态和等级，请使用新的会员管理接口", 400);
        }
        return JsonResult.ok(true);
    }
    private void requireAdmin() {
        User current = AudienceUtils.get();
        if (current == null || current.getId() == null || !"ADMIN".equals(current.getRole())) {
            throw new BizException("仅管理员可以管理会员", 403);
        }
    }
}
