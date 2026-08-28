package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.RefreshToken;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;

@Mapper
public interface RefreshTokenMapper {
    int insert(RefreshToken token);
    RefreshToken selectByToken(@Param("token") String token);
    int deleteByToken(@Param("token") String token);
    int deleteByUserId(@Param("userId") Long userId);
    int deleteExpired(@Param("now") LocalDateTime now, @Param("limit") int limit);
}
