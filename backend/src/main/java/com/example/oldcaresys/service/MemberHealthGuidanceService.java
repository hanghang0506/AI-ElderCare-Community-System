package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.entity.DTO.HealthGuidanceDTO;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.HealthGuidanceMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MemberHealthGuidanceService {
    private final HealthGuidanceMapper mapper;

    public MemberHealthGuidanceService(HealthGuidanceMapper mapper) {
        this.mapper = mapper;
    }

    public List<HealthGuidanceDTO> list(User current) {
        return mapper.selectOwnedList(requireMember(current));
    }

    public HealthGuidanceDTO detail(Long id, User current) {
        HealthGuidanceDTO value = mapper.selectOwnedDetail(id, requireMember(current));
        if (value == null) {
            throw new BizException("健康指导不存在", 404);
        }
        return value;
    }

    @Transactional
    public boolean markRead(Long id, User current) {
        Long userId = requireMember(current);
        if (mapper.markRead(id, userId) != 1) {
            throw new BizException("健康指导不存在", 404);
        }
        return true;
    }

    private Long requireMember(User current) {
        if (current == null || current.getId() == null || !"MEMBER".equals(current.getRole())) {
            throw new BizException("仅会员可以访问自己的健康指导", 403);
        }
        return current.getId();
    }
}
