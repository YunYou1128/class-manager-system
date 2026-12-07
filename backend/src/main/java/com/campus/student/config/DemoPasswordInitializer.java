package com.campus.student.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.campus.student.common.Constants;
import com.campus.student.system.domain.SysUser;
import com.campus.student.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 启动时给「密码仍是占位符 '!'」的账号设置演示密码。
 *
 * 为什么不在 SQL 里写死 BCrypt 哈希：哈希无法手写，写死的值也没人知道对应什么密码。
 * 这里在运行时生成，日志里明确告示，生产环境把 app.demo-password 改掉即可。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DemoPasswordInitializer implements ApplicationRunner {

    private final SysUserMapper sysUserMapper;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.demo-password:123456}")
    private String demoPassword;

    @Override
    public void run(ApplicationArguments args) {
        List<SysUser> pending = sysUserMapper.selectList(Wrappers.<SysUser>lambdaQuery()
                .eq(SysUser::getDeletedAt, Constants.NOT_DELETED)
                .eq(SysUser::getPasswordHash, "!"));

        if (pending.isEmpty()) {
            return;
        }
        String encoded = passwordEncoder.encode(demoPassword);
        for (SysUser u : pending) {
            u.setPasswordHash(encoded);
            sysUserMapper.updateById(u);
        }
        log.warn("已为 {} 个演示账号初始化密码为「{}」，账号名：{}",
                pending.size(), demoPassword,
                pending.stream().map(SysUser::getUsername).toList());
    }
}
