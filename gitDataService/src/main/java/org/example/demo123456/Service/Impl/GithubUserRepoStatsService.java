package org.example.demo123456.Service.Impl;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.util.EntityUtils;
import org.example.demo123456.Token.TokenManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Component
public class GithubUserRepoStatsService {
    @Autowired
    private GithubRepoStatsServiceImpl repoStatsService;
    @Autowired
    private TokenManager tokenManager;
    private final String GITHUB_API_ROOT = "https://api.github.com/";
    private static final int GITHUB_PLATFORM_TYPE = 2;
    private static final int MAX_PAGE = 2;
    private static final int PER_PAGE = 100;

    public GithubUserRepoStatsService() {
    }

    // 修改点1：用户仓库列表查询，实时获取Token+失效切换
    public List<String> getUserAllRepos(String username) throws IOException {
        List<String> repoNames = new ArrayList<>();
        int page = 1;

        while (page <= MAX_PAGE) {
            // 关键：每次分页请求前实时获取GitHub当前可用Token
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String url = String.format("%susers/%s/repos?page=%d&per_page=%d&type=owner",
                    GITHUB_API_ROOT, username, page, PER_PAGE);
            HttpGet request = createAuthRequest(url, currentToken);
            try (CloseableHttpResponse response = repoStatsService.httpClient.execute(request)) {
                tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                int statusCode = response.getStatusLine().getStatusCode();

                // Token失效时自动切换并重试
                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    continue; // 重试当前页
                }
                if (statusCode != 200) {
                    System.err.println("获取用户仓库列表失败，状态码：" + statusCode);
                    break;
                }
                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray repos = JSONArray.parseArray(responseBody);
                if (repos.isEmpty()) break;

                // 排除fork仓库
                for (int i = 0; i < repos.size(); i++) {
                    JSONObject repo = repos.getJSONObject(i);
                    if (!repo.getBooleanValue("fork")) {
                        repoNames.add(repo.getString("name"));
                    }
                }
                page++;
                // 控制请求频率
                Thread.sleep(3000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        System.out.println("✅ 获取到用户 " + username + " 的仓库数量：" + repoNames.size());
        return repoNames;
    }

    public Map<String, Object> statsUserAllRepos(String username) {
        Map<String, Object> finalResult = new HashMap<>();
        Map<String, Map<String, Object>> repoLevelStats = new LinkedHashMap<>();

        try {
            List<String> repoNames = getUserAllRepos(username);
            if (repoNames.isEmpty()) {
                System.err.println("❌ 用户 " + username + " 无有效仓库");
                finalResult.put("repoLevelStats", repoLevelStats);
                return finalResult;
            }

            for (String repoName : repoNames) {
                System.out.println("\n=====================================");
                System.out.println("开始统计仓库：" + username + "/" + repoName);
                System.out.println("=====================================");

                Map<String, Integer> singleRepoStats = repoStatsService.queryRepoStats(username, username, repoName);
                Map<String, Object> stats = new HashMap<>();
                stats.put("mergedPrCount", singleRepoStats.getOrDefault("mergedPrCount", 0));
                stats.put("commitCount", singleRepoStats.getOrDefault("commitCount", 0));
                stats.put("addedLines", singleRepoStats.getOrDefault("addedLines", 0));
                stats.put("deletedLines", singleRepoStats.getOrDefault("deletedLines", 0));
                stats.put("reviewOthersPrCount", singleRepoStats.getOrDefault("reviewOthersPrCount", 0));
                stats.put("reviewApprovedCount", singleRepoStats.getOrDefault("reviewApprovedCount", 0));
                stats.put("validIssueCount", singleRepoStats.getOrDefault("validIssueCount", 0));
                stats.put("solvedIssueCount", singleRepoStats.getOrDefault("solvedIssueCount", 0));
                stats.put("repoStarTotalCount",  singleRepoStats.getOrDefault("repoStarTotalCount", 0));
                stats.put("mediumStarRepoCount", singleRepoStats.getOrDefault("mediumStarRepoCount", 0));
                stats.put("highStarRepoCount", singleRepoStats.getOrDefault("highStarRepoCount", 0));
                stats.put("mostUsedLanguageTypeCount", singleRepoStats.getOrDefault("mostUsedLanguageTypeCount", 0));
                repoLevelStats.put(repoName, stats);
                printRepoStats(repoName, stats);

                // 仓库完成后检查并切换Token
                tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                
                Thread.sleep(2000);
            }

            Map<String, Integer> userLevelStats = getUserLevelStats(username);
            finalResult.put("repoLevelStats", repoLevelStats);
            finalResult.put("userLevelStats", userLevelStats);

        } catch (Exception e) {
            System.err.println("统计用户所有仓库失败：" + e.getMessage());
            e.printStackTrace();
        }
        return finalResult;
    }

    // 修改点2：用户级指标查询，实时获取Token+失效切换
    private Map<String, Integer> getUserLevelStats(String username) throws IOException {
        Map<String, Integer> userStats = new HashMap<>();
        int starTotal = 0;
        int mediumStarRepo = 0;
        int highStarRepo = 0;
        int languageTypeCount = 0;

        Set<String> targetLanguages = new HashSet<>(Arrays.asList("Java", "Python", "Go"));
        Set<String> foundLanguages = new HashSet<>();

        int page = 1;
        while (page <= MAX_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String repoUrl = String.format("%susers/%s/repos?type=owner&page=%d&per_page=%d",
                    GITHUB_API_ROOT, username, page, PER_PAGE);
            HttpGet request = createAuthRequest(repoUrl, currentToken);
            try (CloseableHttpResponse response = repoStatsService.httpClient.execute(request)) {
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    continue;
                }
                if (statusCode != 200) {
                    System.err.println("❌ 用户级指标查询失败，状态码：" + statusCode);
                    break;
                }
                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray repos = JSONArray.parseArray(responseBody);
                if (repos.isEmpty()) break;

                for (int i = 0; i < repos.size(); i++) {
                    JSONObject repo = repos.getJSONObject(i);
                    int starCount = repo.getInteger("stargazers_count") == null ? 0 : repo.getInteger("stargazers_count");
                    starTotal += starCount;
                    if (starCount >= 50 && starCount < 100) mediumStarRepo++;
                    if (starCount >= 100) highStarRepo++;

                    String language = repo.getString("language");
                    if (language != null && !language.trim().isEmpty() && targetLanguages.contains(language.trim())) {
                        foundLanguages.add(language.trim());
                    }
                }
                page++;
                Thread.sleep(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }

        languageTypeCount = foundLanguages.size();
        userStats.put("repoStarTotalCount", starTotal);
        userStats.put("mediumStarRepoCount", mediumStarRepo);
        userStats.put("highStarRepoCount", highStarRepo);
        userStats.put("mostUsedLanguageTypeCount", languageTypeCount);

        return userStats;
    }

    private void printRepoStats(String repoName, Map<String, Object> stats) {
        System.out.println("\n📊 仓库 " + repoName + " 统计结果：");
        System.out.println("1. PR 合并数：\t\t" + stats.get("mergedPrCount"));
        System.out.println("2. 代码提交次数：\t" + stats.get("commitCount"));
        System.out.println("3. 代码新增行数：\t" + stats.get("addedLines"));
        System.out.println("4. 代码删除行数：\t" + stats.get("deletedLines"));
        System.out.println("5. 参与他人PR评审数：\t" + stats.get("reviewOthersPrCount"));
        System.out.println("6. 评审意见被采纳数：\t" + stats.get("reviewApprovedCount"));
        System.out.println("7. 有效发起议题数：\t" + stats.get("validIssueCount"));
        System.out.println("8. 议题被解决数：\t" + stats.get("solvedIssueCount"));
        System.out.println("9. 个人公开仓库星标总数：\t" + stats.get("repoStarTotalCount"));
        System.out.println("10. 星标数 >= 50 且 < 100 的仓库数：\t" + stats.get("mediumStarRepoCount"));
        System.out.println("11. 星标数 >= 100 的仓库数：\t" + stats.get("highStarRepoCount"));
        System.out.println("12. 最常用语言种类数：\t" + stats.get("mostUsedLanguageTypeCount"));
    }

    private HttpGet createAuthRequest(String url, String currentToken) {
        HttpGet request = new HttpGet(url);
        if (currentToken != null && !currentToken.trim().isEmpty()) {
            request.addHeader("Authorization", "Bearer " + currentToken.trim());
        }
        request.addHeader("User-Agent", "GitHub User Repo Stats Service (Java)");
        request.addHeader("Accept", "application/vnd.github.v3+json");
        return request;
    }

    public void shutdown() {
        repoStatsService.shutdownExecutor();
    }
}