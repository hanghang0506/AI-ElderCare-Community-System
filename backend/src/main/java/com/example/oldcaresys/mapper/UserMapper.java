package com.example.oldcaresys.mapper;

import com.example.oldcaresys.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {
    int insert(User user);
    List<User> selectByIdOrPhoneOrRealname(User query);
    User selectByPhone(String phone);
    User selectByEmail(String email);
    User selectById(Long id);
    int updateAvatar(@Param("userId") Long userId, @Param("avatar") String avatar);
    int updatePassword(@Param("userId") Long userId, @Param("password") String password);

}
