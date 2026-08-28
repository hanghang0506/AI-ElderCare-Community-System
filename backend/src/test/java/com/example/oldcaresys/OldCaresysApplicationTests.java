package com.example.oldcaresys;

import org.jasypt.encryption.pbe.StandardPBEStringEncryptor;
import org.jasypt.util.password.StrongPasswordEncryptor;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class OldCaresysApplicationTests {

    @Test
    void contextLoads() {

//        // 加密时使用的密码
//        String password = "123456";
//
//        // 你要解密的密文
//        String encryptedText = "这里放你的密文";
//
//        StandardPBEStringEncryptor encryptor = new StandardPBEStringEncryptor();
//
//        // 必须和加密时的密码一致
//        encryptor.setPassword(password);
//
//        // 必须和加密时算法一致
//        encryptor.setAlgorithm("PBEWithMD5AndDES");
//
//        String plainText = encryptor.decrypt(encryptedText);
//
//        System.out.println("密文：" + encryptedText);
//        System.out.println("明文：" + plainText);
    }
}
