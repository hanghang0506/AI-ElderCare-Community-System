package com.example.oldcaresys.service;

import com.example.oldcaresys.common.BizException;
import com.example.oldcaresys.common.constant.AppointmentPackageStatus;
import com.example.oldcaresys.entity.DTO.*;
import com.example.oldcaresys.entity.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.sql.Connection;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** 阶段二十二：真实 MySQL 验证预约事务、幂等、退款和并发名额控制。 */
@SpringBootTest
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class AppointmentFlowIntegrationTest {
    @Autowired DataSource dataSource;
    @Autowired JdbcTemplate jdbcTemplate;
    @Autowired AdminAppointmentPackageService packageService;
    @Autowired AdminAppointmentSlotService slotService;
    @Autowired MemberAppointmentService memberService;
    private final List<Long> users=new ArrayList<>(); private final List<Long> packages=new ArrayList<>();

    @BeforeAll void migrate() throws Exception{
        Path file=Path.of(System.getProperty("user.dir"),"..","db","migration","V22__appointment_module.sql").normalize();
        try(Connection c=dataSource.getConnection()){ScriptUtils.executeSqlScript(c,new EncodedResource(new FileSystemResource(file),StandardCharsets.UTF_8));}
    }
    @AfterEach void cleanup(){
        for(Long user:users){jdbcTemplate.update("delete from message where user_id=?",user);jdbcTemplate.update("delete from notification_task where user_id=?",user);
            jdbcTemplate.update("delete from points_batch where user_id=?",user);jdbcTemplate.update("delete from points_ledger where user_id=?",user);}
        for(Long p:packages){jdbcTemplate.update("delete from appointment where package_id=?",p);jdbcTemplate.update("delete from appointment_slot where package_id=?",p);jdbcTemplate.update("delete from appointment_package where id=?",p);}
        for(Long user:users)jdbcTemplate.update("delete from user where id=?",user);users.clear();packages.clear();
    }

    @Test void createIsIdempotentAndCancelRestoresPointsAndCapacity(){
        User member=createMember(1000);long packageId=createPackage(200);long slotId=createSlot(packageId,1);
        String requestId=UUID.randomUUID().toString();
        AppointmentCreateResultDTO first=memberService.create(new CreateAppointmentDTO(slotId,requestId),member);
        AppointmentCreateResultDTO duplicate=memberService.create(new CreateAppointmentDTO(slotId,requestId),member);
        assertFalse(first.duplicate());assertTrue(duplicate.duplicate());assertEquals(800,points(member.getId()));
        assertEquals(1,currentCount(slotId));assertEquals(1,ledgerCount(member.getId(),"APPOINTMENT_DEDUCT"));
        AppointmentCancelResultDTO canceled=memberService.cancel(first.appointmentId(),new CancelAppointmentDTO("临时有事"),member);
        assertFalse(canceled.duplicate());assertEquals(1000,points(member.getId()));assertEquals(0,currentCount(slotId));
        assertEquals(1,ledgerCount(member.getId(),"APPOINTMENT_REFUND"));
    }

    @Test void concurrentBookingNeverExceedsCapacity() throws Exception{
        User first=createMember(1000),second=createMember(1000);long packageId=createPackage(100);long slotId=createSlot(packageId,1);
        AtomicInteger success=new AtomicInteger(),conflict=new AtomicInteger();CountDownLatch ready=new CountDownLatch(2),start=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)){
            for(User member:List.of(first,second))pool.submit(()->{ready.countDown();start.await();try{memberService.create(new CreateAppointmentDTO(slotId,UUID.randomUUID().toString()),member);success.incrementAndGet();}
                catch(BizException e){if(e.getCode()==409)conflict.incrementAndGet();else throw e;}return null;});
            assertTrue(ready.await(5,TimeUnit.SECONDS));start.countDown();pool.shutdown();assertTrue(pool.awaitTermination(10,TimeUnit.SECONDS));
        }
        assertEquals(1,success.get());assertEquals(1,conflict.get());assertEquals(1,currentCount(slotId));
        assertEquals(1,jdbcTemplate.queryForObject("select count(*) from appointment where slot_id=?",Integer.class,slotId));
    }

    private long createPackage(int price){var dto=new AdminAppointmentPackageSaveDTO("阶段22套餐"+UUID.randomUUID(),null,"测试",price,"会员",List.of("血常规"), AppointmentPackageStatus.ENABLED);
        long id=packageService.create(dto,admin()).getId();packages.add(id);return id;}
    private long createSlot(long packageId,int capacity){LocalDate date=LocalDate.now().plusDays(2);slotService.generate(packageId,new BatchGenerateSlotsDTO(date,date,List.of(new AppointmentTimeRangeDTO(LocalTime.of(9,0),LocalTime.of(10,0))),capacity),admin());
        return jdbcTemplate.queryForObject("select id from appointment_slot where package_id=? and appoint_date=?",Long.class,packageId,date);}
    private User createMember(int points){String phone="18"+String.format("%09d",Math.floorMod(System.nanoTime(),1_000_000_000L));
        jdbcTemplate.update("insert into user(phone,password,member_level,points,status,role,deleted) values(?,'test','NORMAL',?,'ENABLED','MEMBER',0)",phone,points);
        long userId=jdbcTemplate.queryForObject("select id from user where phone=?",Long.class,phone);users.add(userId);
        jdbcTemplate.update("insert into points_ledger(user_id,change_amount,balance_after,type,idempotency_key,reason) values(?,?,?,'MIGRATION_INITIAL',?,'测试初始积分')",userId,points,points,"APPOINTMENT_TEST:"+userId);
        long ledgerId=jdbcTemplate.queryForObject("select id from points_ledger where idempotency_key=?",Long.class,"APPOINTMENT_TEST:"+userId);
        jdbcTemplate.update("insert into points_batch(user_id,source_ledger_id,original_points,remaining_points,status) values(?,?,?,?, 'ACTIVE')",userId,ledgerId,points,points);
        User u=new User();u.setId(userId);u.setRole("MEMBER");return u;}
    private User admin(){User u=new User();u.setId(1L);u.setRole("ADMIN");return u;}
    private int points(long user){return jdbcTemplate.queryForObject("select points from user where id=?",Integer.class,user);}
    private int currentCount(long slot){return jdbcTemplate.queryForObject("select current_count from appointment_slot where id=?",Integer.class,slot);}
    private int ledgerCount(long user,String type){return jdbcTemplate.queryForObject("select count(*) from points_ledger where user_id=? and type=?",Integer.class,user,type);}
}
