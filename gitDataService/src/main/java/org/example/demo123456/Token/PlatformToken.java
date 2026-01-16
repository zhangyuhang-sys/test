package org.example.demo123456.Token;

import java.util.Date;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Token实体类：
 * apiCallCount：真实API调用次数
 */
public class PlatformToken {
    // Token值
    private String token;
    // 平台类型（Gitee/GitHub）
    private String platform;
    // API调用计数
    private AtomicInteger apiCallCount = new AtomicInteger(0);
    // 暂停到期时间戳（核心：用于判断 Token 是否在1小时暂停期内）
    private AtomicLong pauseExpireTime = new AtomicLong(0);

    public String getToken() {
        return token;
    }

    public void setToken(String token) {
        this.token = token;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public AtomicInteger getApiCallCount() {
        return apiCallCount;
    }

    public void setApiCallCount(AtomicInteger apiCallCount) {
        this.apiCallCount = apiCallCount;
    }

    public AtomicLong getPauseExpireTime() {
        return pauseExpireTime;
    }

    public void setPauseExpireTime(AtomicLong pauseExpireTime) {
        this.pauseExpireTime = pauseExpireTime;
    }
}