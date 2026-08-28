package com.example.oldcaresys.entity.DTO;

import java.time.LocalDateTime;

public record AiSessionDTO(Long id, String sessionName,
                           LocalDateTime createTime, LocalDateTime updateTime) {
}
