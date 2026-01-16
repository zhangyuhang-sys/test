package org.example.demo123456.Token;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONObject;
import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Token 管理器：
 * 1.  统计真实API调用次数
 * 2.  核心规则：从配置文件读取切换阈值、暂停阈值
 */


@Component
@Data
public class TokenManager {
    // ========== 配置文件注入（兼容空值，不报错） ==========
    @Value("${token.switch-threshold:100}")
    private int tokenSwitchThreshold; // 单个Token切换阈值（≥100次）

    @Value("${token.pause-threshold:4000}")
    private int tokenPauseThreshold; // 单个Token暂停阈值（≥4000次）

    @Value("#{'${token.gitee.tokens:}'.split(',')}")
    private List<String> giteeTokenList; // Gitee Token列表（兼容空配置）

    @Value("#{'${token.github.tokens:}'.split(',')}")
    private List<String> githubTokenList; // GitHub Token列表（兼容空配置）

    // 平台-Token列表映射（key：平台类型字符串 "1"/"2"）
    private Map<String, List<PlatformToken>> platformTokenMap = new ConcurrentHashMap<>();
    // 平台-当前Token索引映射（key：平台类型字符串 "1"/"2"）
    private Map<String, AtomicInteger> platformTokenIndexMap = new ConcurrentHashMap<>();

    // 初始化方法（PostConstruct：Spring容器初始化后执行）
    @PostConstruct
    public void init() {
        initDefaultTokens();
    }

    /**
     * 初始化Token列表，过滤空值，兼容空配置
     */
    private void initDefaultTokens() {
        // 初始化Gitee Token（平台类型1）
        List<PlatformToken> giteePlatformTokens = new ArrayList<>();
        if (!CollectionUtils.isEmpty(giteeTokenList)) {
            for (String tokenStr : giteeTokenList) {
                String trimToken = tokenStr.trim();
                if (!trimToken.isEmpty()  && !trimToken.equals("null")) { // 过滤示例token和null字符串
                    PlatformToken platformToken = new PlatformToken();
                    platformToken.setToken(trimToken);
                    platformToken.setPlatform("Gitee");
                    giteePlatformTokens.add(platformToken);
                }
            }
        }

        // 初始化GitHub Token（平台类型2）
        List<PlatformToken> githubPlatformTokens = new ArrayList<>();
        if (!CollectionUtils.isEmpty(githubTokenList)) {
            for (String tokenStr : githubTokenList) {
                String trimToken = tokenStr.trim();
                if (!trimToken.isEmpty() && !trimToken.equals("null")) { // 过滤空值和null字符串
                    PlatformToken platformToken = new PlatformToken();
                    platformToken.setToken(trimToken);
                    platformToken.setPlatform("GitHub");
                    githubPlatformTokens.add(platformToken);
                }
            }
        }

        // 构建平台-Token映射
        platformTokenMap.put("1", giteePlatformTokens);
        platformTokenMap.put("2", githubPlatformTokens);

        // 初始化Token索引（每个平台从第0个Token开始使用）
        platformTokenIndexMap.put("1", new AtomicInteger(0));
        platformTokenIndexMap.put("2", new AtomicInteger(0));

        System.out.println("✅ TokenManager初始化完成");
        System.out.println("📊 Gitee Token数量：" + giteePlatformTokens.size());
        System.out.println("📊 GitHub Token数量：" + githubPlatformTokens.size());
        
        // 打印具体的Token信息（仅显示前缀，保护敏感信息）
        for (int i = 0; i < githubPlatformTokens.size(); i++) {
            PlatformToken token = githubPlatformTokens.get(i);
            System.out.println("   GitHub Token[" + i + "]：" + token.getToken().substring(0, Math.min(10, token.getToken().length())) + "...");
        }
    }

    /**
     * 获取当前正在使用的Token（根据平台类型）
     */
    public String getCurrentUsingToken(Integer platformType) {
        String platformKey = platformType.toString();
        List<PlatformToken> tokenList = platformTokenMap.get(platformKey);
        if (CollectionUtils.isEmpty(tokenList)) {
            System.err.println("❌ 平台[" + platformType + "]无可用Token");
            return null;
        }

        int currentIndex = platformTokenIndexMap.get(platformKey).get();
        PlatformToken currentToken = tokenList.get(currentIndex);

        // 检查当前Token是否暂停使用
        if (isTokenPaused(currentToken)) {
            System.out.println("⚠️ Token[" + currentToken.getToken() + "]暂停使用，正在切换...");
            // 切换到下一个可用Token
            switchToNextAvailableToken(platformType);
            currentIndex = platformTokenIndexMap.get(platformKey).get();
            currentToken = tokenList.get(currentIndex);
        } 

        return currentToken.getToken();
    }

    /**
     * 检查Token是否暂停使用（API调用次数≥暂停阈值）
     */
    private boolean isTokenPaused(PlatformToken token) {
        long currentTime = System.currentTimeMillis();
        return token.getApiCallCount().get() >= tokenPauseThreshold && 
               currentTime < token.getPauseExpireTime().get();
    }

    /**
     * 切换到下一个可用Token
     */
    private void switchToNextAvailableToken(Integer platformType) {
        String platformKey = platformType.toString();
        List<PlatformToken> tokenList = platformTokenMap.get(platformKey);
        if (CollectionUtils.isEmpty(tokenList)) {
            return;
        }

        // 如果只有一个Token，不需要切换
        if (tokenList.size() == 1) {
            System.out.println("⚠️ 平台[" + platformType + "]只有一个Token，无法切换");
            return;
        }

        int currentIndex = platformTokenIndexMap.get(platformKey).get();
        AtomicInteger indexRef = platformTokenIndexMap.get(platformKey);

        // 找到下一个未暂停的Token
        for (int i = 1; i < tokenList.size(); i++) {
            int testIndex = (currentIndex + i) % tokenList.size();
            PlatformToken testToken = tokenList.get(testIndex);
            if (!isTokenPaused(testToken)) {
                indexRef.set(testIndex);
                System.out.println("✅ 已切换到Token索引：" + testIndex + 
                                 "，Token：" + testToken.getToken().substring(0, 5) + "...");
                return;
            }
        }

        // 如果所有Token都暂停，重置第一个Token的暂停状态
        PlatformToken firstToken = tokenList.get(0);
        firstToken.getPauseExpireTime().set(0);
        indexRef.set(0);
        System.out.println("⚠️ 所有Token均暂停，重置第一个Token的暂停状态");
    }

    /**
     * 增加API调用次数（每次真实HTTP请求后调用）
     */
    public void incrementApiCallCount(Integer platformType) {
        String platformKey = platformType.toString();
        List<PlatformToken> tokenList = platformTokenMap.get(platformKey);
        if (CollectionUtils.isEmpty(tokenList)) {
            return;
        }

        int currentIndex = platformTokenIndexMap.get(platformKey).get();
        PlatformToken currentToken = tokenList.get(currentIndex);
        int newCount = currentToken.getApiCallCount().incrementAndGet();

        System.out.println("📈 平台[" + platformType + "] Token调用次数：" + newCount);

        // 检查是否达到暂停阈值
        if (newCount >= tokenPauseThreshold) {
            long pauseExpireTime = System.currentTimeMillis() + 3600000; // 1小时后恢复
            currentToken.getPauseExpireTime().set(pauseExpireTime);
            System.out.println("⏸️ Token[" + currentToken.getToken() + "]达到暂停阈值(" + 
                             tokenPauseThreshold + "次)，暂停使用1小时");
        }
        
        // 检查是否达到切换阈值，如果是则切换到下一个可用Token
        if (newCount % tokenSwitchThreshold == 0) {
            System.out.println("🔄 Token[" + currentToken.getToken() + "]达到切换阈值(" + 
                             tokenSwitchThreshold + "次)，自动切换到下一个Token");
            switchToNextAvailableToken(platformType);
        }
    }

    /**
     * 仓库完成后检查并切换Token
     */
    public void checkAndSwitchTokenAfterRepo(Integer platformType) {
        String platformKey = platformType.toString();
        List<PlatformToken> tokenList = platformTokenMap.get(platformKey);
        if (CollectionUtils.isEmpty(tokenList)) {
            return;
        }

        int currentIndex = platformTokenIndexMap.get(platformKey).get();
        PlatformToken currentToken = tokenList.get(currentIndex);
        int currentCount = currentToken.getApiCallCount().get();

        // 如果当前Token达到切换阈值，切换到下一个可用Token
        if (currentCount >= tokenSwitchThreshold && currentCount % tokenSwitchThreshold == 0) {
            System.out.println("🔄 仓库完成后检查Token[" + currentToken.getToken() + "]达到切换阈值(" + 
                             tokenSwitchThreshold + "次)，自动切换到下一个Token");
            switchToNextAvailableToken(platformType);
        }
    }

    /**
     * 重置所有Token的API调用次数（定时任务调用）
     */
    public void resetAllApiCallCount(Integer platformType) {
        List<String> platformKeys = new ArrayList<>();
        if (platformType != null) {
            platformKeys.add(platformType.toString());
        } else {
            platformKeys.add("1");
            platformKeys.add("2");
        }

        for (String key : platformKeys) {
            List<PlatformToken> tokenList = platformTokenMap.get(key);
            if (!CollectionUtils.isEmpty(tokenList)) {
                for (PlatformToken token : tokenList) {
                    token.getApiCallCount().set(0);
                    token.getPauseExpireTime().set(0); // 清除暂停状态
                }
            }
        }
        System.out.println("✅ 已重置平台[" + platformType + "]所有Token的API调用次数和暂停状态");
    }

    /**
     * 获取可用Token（非暂停状态）
     */
    public String getAvailableToken(Integer platformType) {
        String platformKey = platformType.toString();
        List<PlatformToken> tokenList = platformTokenMap.get(platformKey);
        if (CollectionUtils.isEmpty(tokenList)) {
            return null;
        }

        // 查找非暂停状态的Token
        for (int i = 0; i < tokenList.size(); i++) {
            PlatformToken token = tokenList.get(i);
            if (!isTokenPaused(token)) {
                platformTokenIndexMap.get(platformKey).set(i);
                return token.getToken();
            }
        }

        // 如果所有Token都暂停，返回第一个Token（已重置暂停状态）
        PlatformToken firstToken = tokenList.get(0);
        firstToken.getPauseExpireTime().set(0);
        platformTokenIndexMap.get(platformKey).set(0);
        return firstToken.getToken();
    }
    
    /**
     * 获取当前Token索引
     */
    public int getCurrentTokenIndex(Integer platformType) {
        String platformKey = platformType.toString();
        return platformTokenIndexMap.get(platformKey).get();
    }
    
    /**
     * 获取当前Token对象
     */
    public PlatformToken getCurrentTokenObject(Integer platformType) {
        String platformKey = platformType.toString();
        List<PlatformToken> tokenList = platformTokenMap.get(platformKey);
        if (CollectionUtils.isEmpty(tokenList)) {
            return null;
        }
        
        int currentIndex = platformTokenIndexMap.get(platformKey).get();
        return tokenList.get(currentIndex);
    }
}