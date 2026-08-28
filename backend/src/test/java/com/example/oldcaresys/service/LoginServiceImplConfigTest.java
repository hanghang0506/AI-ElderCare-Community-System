package com.example.oldcaresys.service;

import com.example.oldcaresys.entity.DTO.Login;
import com.example.oldcaresys.entity.User;
import com.example.oldcaresys.mapper.UserMapper;
import com.example.oldcaresys.service.serviceImpl.LoginServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class LoginServiceImplConfigTest {

    @Mock
    private UserMapper userMapper;
    @Mock
    private PointsService pointsService;
    @InjectMocks
    private LoginServiceImpl loginService;

    @Test
    void registrationCreatesZeroBalanceThenGrantsTrackedBonus() {
        Login login = new Login();
        login.setPhone("13800138000");
        login.setPassword("123456");
        when(userMapper.selectByPhone(login.getPhone())).thenReturn(null);
        doAnswer(invocation -> {
            User inserted = invocation.getArgument(0);
            inserted.setId(88L);
            return 1;
        }).when(userMapper).insert(any(User.class));

        assertTrue(loginService.register(login));

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userMapper).insert(captor.capture());
        assertEquals(0, captor.getValue().getPoints());
        verify(pointsService).grantRegisterBonus(88L);
    }
}
