package org.example.demo123456.Service.Impl;


import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.example.demo123456.Service.IRepoStatsService;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.conn.PoolingHttpClientConnectionManager;
import org.example.demo123456.Token.TokenManager;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;


@Component
public class GithubRepoStatsServiceImpl implements IRepoStatsService {
    private static final String GITHUB_API_ROOT = "https://api.github.com/";
    protected final CloseableHttpClient httpClient;
    @Autowired
    private TokenManager tokenManager;
    private static final long BASE_REQUEST_INTERVAL = 1000;
    private static final long HIGH_FREQ_INTERVAL = 2000;
    private final AtomicInteger totalRequestCount = new AtomicInteger(0);
    private static final int MAX_PAGE = 1;
    private static final int PER_PAGE = 100;
    private static final int PROGRESS_THRESHOLD = 10;
    private static final int GITHUB_PLATFORM_TYPE = 2;

    private final ExecutorService executorService = new ThreadPoolExecutor(
            2, 3, 60L, TimeUnit.SECONDS, new LinkedBlockingQueue<>()
    );

    public GithubRepoStatsServiceImpl() {
        PoolingHttpClientConnectionManager cm = new PoolingHttpClientConnectionManager();
        cm.setMaxTotal(15);
        cm.setDefaultMaxPerRoute(5);
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(5000)
                .setSocketTimeout(10000)
                .setConnectionRequestTimeout(5000)
                .build();
        this.httpClient = HttpClients.custom()
                .setConnectionManager(cm)
                .setDefaultRequestConfig(requestConfig)
                .build();
    }

    @Override
    public Map<String, Integer> queryRepoStats(String targetUsername, String repoOwner, String repoName) {
        System.out.println("===== 开始查询 GitHub 仓库统计 =====");
        String targetUser = targetUsername == null ? "" : targetUsername.trim();
        String owner = repoOwner == null ? "" : repoOwner.trim();
        String repo = repoName == null ? "" : repoName.trim();
        if (targetUser.isEmpty() || owner.isEmpty() || repo.isEmpty()) {
            System.err.println("错误：目标用户名/仓库所有者/仓库名不能为空！");
            return getEmptyResult();
        }

        System.out.println("✅ 跳过Token验证，直接执行业务查询");

        Map<String, Integer> result = new HashMap<>();
        try {
            System.out.println("\n[1/6] 正在查询 PR 合并数...");
            int mergedPrCount = getMergedPrCount(owner, repo, targetUser);

            System.out.println("\n[2/6] 正在查询代码提交次数...");
            int commitCount = getCommitCount(owner, repo, targetUser);

            System.out.println("\n[3/6] 正在查询代码增删行数...");
            Map<String, Integer> codeLineStats = getCodeLineStats(owner, repo, targetUser);
            int addedLines = codeLineStats.getOrDefault("addedLines", 0);
            int deletedLines = codeLineStats.getOrDefault("deletedLines", 0);

            System.out.println("\n[4/6] 正在查询参与他人评审数...");
            Map<String, Integer> reviewStats = getReviewStats(owner, repo, targetUser);
            int reviewOthersPrCount = reviewStats.getOrDefault("reviewOthersPrCount", 0);
            int reviewApprovedCount = reviewStats.getOrDefault("reviewApprovedCount", 0);

            System.out.println("\n[5/6] 正在查询有效发起议题数...");
            Map<String, Integer> validStats = getValidIssueCount(owner, repo, targetUser);
            int validIssueCount = validStats.getOrDefault("validIssueCount", 0);
            int solvedIssueCount = validStats.getOrDefault("solvedIssueCount", 0);

            System.out.println("\n[6/6] 正在查询个人公开仓库星标统计...");
            Map<String, Integer> starStats = getUserRepoStarStats(targetUser);
            int repoStarTotalCount = starStats.get("totalStars");
            int mediumStarRepoCount = starStats.get("mediumStarRepoCount");
            int highStarRepoCount = starStats.get("highStarRepoCount");

            System.out.println("\n[7/7] 正在查询最常用语言种类数...");
            int mostUsedLanguageTypeCount = getMostUsedLanguageTypeCount(targetUser);

            result.put("mergedPrCount", mergedPrCount);
            result.put("commitCount", commitCount);
            result.put("addedLines", addedLines);
            result.put("deletedLines", deletedLines);
            result.put("reviewOthersPrCount", reviewOthersPrCount);
            result.put("reviewApprovedCount", reviewApprovedCount);
            result.put("validIssueCount", validIssueCount);
            result.put("solvedIssueCount", solvedIssueCount);
            result.put("repoStarTotalCount", repoStarTotalCount);
            result.put("mediumStarRepoCount", mediumStarRepoCount);
            result.put("highStarRepoCount", highStarRepoCount);
            result.put("mostUsedLanguageTypeCount", mostUsedLanguageTypeCount);

            // 打印完整的统计结果
            printRepoStats(repoOwner + "/" + repoName, result);

            System.out.println("\n===== 📝 仓库查询完成统计 =====");
            System.out.println("累计发起 GitHub API 请求数：" + totalRequestCount.get());

        } catch (Exception e) {
            System.err.println("\n查询异常：" + e.getMessage());
            e.printStackTrace();
            result = getEmptyResult();
        }
        return result;
    }

    private void printRepoStats(String repoFullName, Map<String, Integer> stats) {
        System.out.println("\n📊 仓库 " + repoFullName + " 统计结果：");
        System.out.println("1. PR 合并数：" + stats.get("mergedPrCount"));
        System.out.println("2. 代码提交次数：" + stats.get("commitCount"));
        System.out.println("3. 代码新增行数：" + stats.get("addedLines"));
        System.out.println("4. 代码删除行数：" + stats.get("deletedLines"));
        System.out.println("5. 参与他人 PR 评审数：" + stats.get("reviewOthersPrCount"));
        System.out.println("6. 评审意见被采纳数：" + stats.get("reviewApprovedCount"));
        System.out.println("7. 有效发起议题数：\t" + stats.get("validIssueCount"));
        System.out.println("8. 议题被解决数：\t" + stats.get("solvedIssueCount"));
        System.out.println("9. 个人公开仓库星标总数：\t" + stats.get("repoStarTotalCount"));
        System.out.println("10. 星标数 >= 50 且 < 100 的仓库数：\t" + stats.get("mediumStarRepoCount"));
        System.out.println("11. 星标数 >= 100 的仓库数：\t" + stats.get("highStarRepoCount"));
        System.out.println("12. 最常用语言种类数：\t" + stats.get("mostUsedLanguageTypeCount"));
    }

    public void shutdownExecutor() {
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            executorService.shutdownNow();
            Thread.currentThread().interrupt();
        }
        System.out.println("✅ 线程池已安全关闭");
    }

    // 修改点1：分页请求中实时获取Token，401/403自动切换并重试
    private int getMergedPrCount(String owner, String repo, String targetUser) throws IOException {
        int total = 0;
        int page = 1;
        while (page <= MAX_PAGE) {
            // 关键：每次分页请求前实时获取当前可用Token（GitHub平台类型=2）
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String url = String.format(
                    "%srepos/%s/%s/pulls?state=closed&merged=true&author=%s&page=%d&per_page=%d",
                    GITHUB_API_ROOT, owner, repo, targetUser, page, PER_PAGE
            );
            HttpGet request = createAuthRequest(url, BASE_REQUEST_INTERVAL, currentToken);
            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                // Token失效/禁止访问时，立即切换Token并重试当前页
                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    continue; // 不递增page，重试当前分页
                }
                if (statusCode != 200) break;

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray prs = JSON.parseArray(responseBody);
                if (prs.isEmpty()) break;

                total += prs.size();
                page++;
            }
        }
        return total;
    }

    // 修改点2：提交次数查询，实时获取Token+失效切换
    private int getCommitCount(String owner, String repo, String targetUser) throws IOException {
        int total = 0;
        int page = 1;
        while (page <= MAX_PAGE) {
            // 关键：实时获取GitHub当前可用Token
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String url = String.format(
                    "%srepos/%s/%s/commits?author=%s&page=%d&per_page=%d",
                    GITHUB_API_ROOT, owner, repo, targetUser, page, PER_PAGE
            );
            HttpGet request = createAuthRequest(url, BASE_REQUEST_INTERVAL, currentToken);
            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    continue;
                }
                if (statusCode != 200) break;

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray commits = JSON.parseArray(responseBody);
                if (commits.isEmpty()) break;

                total += commits.size();
                page++;
            }
        }
        return total;
    }

    // 修改点3：代码行数统计，实时获取Token+失效切换
    private Map<String, Integer> getCodeLineStats(String owner, String repo, String targetUser) throws IOException {
        Map<String, Integer> result = new HashMap<>();
        result.put("addedLines", 0);
        result.put("deletedLines", 0);

        List<String> commitShas = new ArrayList<>();
        int page = 1;
        while (page <= MAX_PAGE) {
            // 实时获取Token
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String listUrl = String.format(
                    "%srepos/%s/%s/commits?author=%s&page=%d&per_page=%d",
                    GITHUB_API_ROOT, owner, repo, targetUser, page, PER_PAGE
            );
            HttpGet listRequest = createAuthRequest(listUrl, BASE_REQUEST_INTERVAL, currentToken);
            try (CloseableHttpResponse listResponse = httpClient.execute(listRequest)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                printRequestProgress();
                int statusCode = listResponse.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    continue;
                }
                if (statusCode != 200) break;

                String listBody = EntityUtils.toString(listResponse.getEntity(), StandardCharsets.UTF_8);
                JSONArray commits = JSON.parseArray(listBody);
                if (commits.isEmpty()) break;

                for (int i = 0; i < commits.size(); i++) {
                    JSONObject commit = commits.getJSONObject(i);
                    commitShas.add(commit.getString("sha"));
                }
                page++;
            }
        }

        List<Future<Map<String, Integer>>> futures = new ArrayList<>();
        for (String sha : commitShas) {
            // 移除 finalCurrentToken 捕获，在任务内部实时获取
            futures.add(executorService.submit(() -> {
                // 关键：任务内部实时获取最新 Token，而非外部捕获
                String latestToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
                String shaUrl = String.format(
                        "%srepos/%s/%s/commits/%s",
                        GITHUB_API_ROOT, owner, repo, sha
                );
                HttpGet shaRequest = createAuthRequest(shaUrl, HIGH_FREQ_INTERVAL, latestToken);
                try (CloseableHttpResponse shaResponse = httpClient.execute(shaRequest)) {
                    totalRequestCount.incrementAndGet();
                    tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                    printRequestProgress();
                    int statusCode = shaResponse.getStatusLine().getStatusCode();

                    if (statusCode == 401 || statusCode == 403) {
                        tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                        return Collections.emptyMap();
                    }
                    if (statusCode != 200) return Collections.emptyMap();

                    String shaBody = EntityUtils.toString(shaResponse.getEntity(), StandardCharsets.UTF_8);
                    JSONObject commitDetail = JSON.parseObject(shaBody);
                    JSONObject stats = commitDetail.getJSONObject("stats");
                    if (stats == null) return Collections.emptyMap();

                    Map<String, Integer> commitStats = new HashMap<>();
                    commitStats.put("added", stats.getInteger("additions") != null ? stats.getInteger("additions") : 0);
                    commitStats.put("deleted", stats.getInteger("deletions") != null ? stats.getInteger("deletions") : 0);
                    return commitStats;
                }
            }));
        }

        for (Future<Map<String, Integer>> future : futures) {
            try {
                Map<String, Integer> commitStats = future.get();
                result.put("addedLines", result.get("addedLines") + commitStats.getOrDefault("added", 0));
                result.put("deletedLines", result.get("deletedLines") + commitStats.getOrDefault("deleted", 0));
            } catch (InterruptedException | ExecutionException e) {
                System.err.println("获取提交行数失败：" + e.getMessage());
            }
        }
        return result;
    }

    // 修改点4：PR评审统计，实时获取Token+失效切换
    private Map<String, Integer> getReviewStats(String owner, String repo, String targetUser) throws IOException {
        Map<String, Integer> result = new HashMap<>();
        result.put("reviewOthersPrCount", 0);
        result.put("reviewApprovedCount", 0);

        List<JSONObject> targetPRs = new ArrayList<>();
        int page = 1;
        while (page <= MAX_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String prListUrl = String.format(
                    "%srepos/%s/%s/pulls?state=all&page=%d&per_page=%d",
                    GITHUB_API_ROOT, owner, repo, page, PER_PAGE
            );
            HttpGet prRequest = createAuthRequest(prListUrl, BASE_REQUEST_INTERVAL, currentToken);
            try (CloseableHttpResponse prResponse = httpClient.execute(prRequest)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                printRequestProgress();
                int statusCode = prResponse.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    continue;
                }
                if (statusCode != 200) break;

                String prBody = EntityUtils.toString(prResponse.getEntity(), StandardCharsets.UTF_8);
                JSONArray prs = JSON.parseArray(prBody);
                if (prs.isEmpty()) break;

                for (int i = 0; i < prs.size(); i++) {
                    JSONObject pr = prs.getJSONObject(i);
                    String creatorLogin = pr.getJSONObject("user").getString("login");
                    if (!targetUser.equals(creatorLogin)) {
                        targetPRs.add(pr);
                    }
                }
                page++;
            }
        }
        System.out.println("筛选后需检查的PR数量：" + targetPRs.size());

        List<Future<Map<String, Integer>>> futures = new ArrayList<>();
        for (JSONObject pr : targetPRs) {
            int prNumber = pr.getInteger("number");
            String prCreatorLogin = pr.getJSONObject("user").getString("login");
            futures.add(executorService.submit(() -> {
                Map<String, Integer> reviewResult = new HashMap<>();
                reviewResult.put("reviewCount", 0);
                reviewResult.put("approvedCount", 0);

                System.out.println(String.format("检查PR #%d，创建者：%s，目标用户：%s",
                        prNumber, prCreatorLogin, targetUser));

                String reviewUrl = String.format(
                        "%srepos/%s/%s/pulls/%d/reviews",
                        GITHUB_API_ROOT, owner, repo, prNumber
                );
                // 实时获取Token
                String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
                HttpGet reviewRequest = createAuthRequest(reviewUrl, HIGH_FREQ_INTERVAL, currentToken);
                try (CloseableHttpResponse reviewResponse = httpClient.execute(reviewRequest)) {
                    totalRequestCount.incrementAndGet();
                    tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                    printRequestProgress();
                    int reviewStatusCode = reviewResponse.getStatusLine().getStatusCode();

                    if (reviewStatusCode == 401 || reviewStatusCode == 403) {
                        tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                        return reviewResult;
                    }
                    if (reviewStatusCode != 200) {
                        System.err.println("PR #" + prNumber + " 评审请求失败，状态码：" + reviewStatusCode);
                        return reviewResult;
                    }

                    String reviewBody = EntityUtils.toString(reviewResponse.getEntity(), StandardCharsets.UTF_8);
                    JSONArray reviews = JSON.parseArray(reviewBody);
                    System.out.println("PR #" + prNumber + " 评审记录数：" + reviews.size());

                    for (int j = 0; j < reviews.size(); j++) {
                        JSONObject review = reviews.getJSONObject(j);
                        JSONObject reviewUser = review.getJSONObject("user");
                        if (reviewUser != null && targetUser.equals(reviewUser.getString("login"))) {
                            String reviewState = review.getString("state");
                            System.out.println(String.format(
                                    "PR #%d：目标用户评审状态 = %s", prNumber, reviewState
                            ));
                            reviewResult.put("reviewCount", 1);
                            if ("APPROVED".equals(reviewState.toUpperCase())) {
                                reviewResult.put("approvedCount", 1);
                            }
                            break;
                        }
                    }
                }
                return reviewResult;
            }));
        }

        for (Future<Map<String, Integer>> future : futures) {
            try {
                Map<String, Integer> reviewResult = future.get();
                result.put("reviewOthersPrCount", result.get("reviewOthersPrCount") + reviewResult.get("reviewCount"));
                result.put("reviewApprovedCount", result.get("reviewApprovedCount") + reviewResult.get("approvedCount"));
            } catch (InterruptedException | ExecutionException e) {
                System.err.println("获取评审记录失败：" + e.getMessage());
            }
        }

        System.out.println("\n评审统计结果：");
        System.out.println("参与他人PR评审数：" + result.get("reviewOthersPrCount"));
        System.out.println("评审意见被采纳数：" + result.get("reviewApprovedCount"));
        return result;
    }

    // 修改点5：议题统计，实时获取Token+失效切换
    private Map<String, Integer> getValidIssueCount(String owner, String repo, String targetUser) throws IOException {
        int validIssueCount = 0;
        int solvedIssueCount = 0;
        int page = 1;
        while (page <= MAX_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String issueUrl = String.format(
                    "%srepos/%s/%s/issues?state=all&author=%s&page=%d&per_page=%d",
                    GITHUB_API_ROOT, owner, repo, targetUser, page, PER_PAGE
            );
            HttpGet request = createAuthRequest(issueUrl, BASE_REQUEST_INTERVAL, currentToken);

            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    page++;
                    continue;
                }
                if (statusCode == 404 || statusCode != 200) {
                    page++;
                    continue;
                }

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray issues = JSON.parseArray(responseBody);
                if (issues.isEmpty()) {
                    break;
                }

                for (int i = 0; i < issues.size(); i++) {
                    JSONObject issue = issues.getJSONObject(i);
                    String state = issue.getString("state");
                    validIssueCount++;
                    if ("closed".equalsIgnoreCase(state)) {
                        solvedIssueCount++;
                    }
                    System.out.println("  ✅ 发起议题：#" + issue.getInteger("number") + " - " + issue.getString("title") +
                            " (状态: " + state + ")");
                }
                page++;
            } catch (Exception e) {
                System.err.println("⚠️ 议题查询异常：" + e.getMessage());
                page++;
                continue;
            }
        }

        System.out.println("用户发起的有效议题数：" + validIssueCount);
        System.out.println("用户发起的已解决议题数：" + solvedIssueCount);

        Map<String, Integer> result = new HashMap<>();
        result.put("validIssueCount", validIssueCount);
        result.put("solvedIssueCount", solvedIssueCount);
        return result;
    }

    // 获取用户仓库星标统计
    private Map<String, Integer> getUserRepoStarStats(String targetUser) throws IOException {
        Map<String, Integer> result = new HashMap<>();
        int starTotalCount = 0;
        int mediumStarRepoCount = 0;
        int highStarRepoCount = 0;
        int page = 1;

        while (page <= MAX_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String repoUrl = String.format(
                    "%susers/%s/repos?type=owner&page=%d&per_page=%d",
                    GITHUB_API_ROOT, targetUser, page, PER_PAGE
            );
            HttpGet request = createAuthRequest(repoUrl, BASE_REQUEST_INTERVAL, currentToken);

            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    page++;
                    continue;
                }
                if (statusCode != 200) {
                    page++;
                    continue;
                }

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray repos = JSON.parseArray(responseBody);
                if (repos.isEmpty()) {
                    break;
                }

                for (int i = 0; i < repos.size(); i++) {
                    JSONObject repo = repos.getJSONObject(i);
                    if (!repo.getBooleanValue("private")) { // 只统计公开仓库
                        int starCount = repo.getInteger("stargazers_count") != null ? repo.getInteger("stargazers_count") : 0;
                        starTotalCount += starCount;

                        if (starCount >= 50 && starCount < 100) {
                            mediumStarRepoCount++;
                        } else if (starCount >= 100) {
                            highStarRepoCount++;
                        }
                    }
                }
                page++;
            } catch (Exception e) {
                System.err.println("⚠️ 仓库星标统计查询异常：" + e.getMessage());
                page++;
                continue;
            }
        }

        result.put("totalStars", starTotalCount);
        result.put("mediumStarRepoCount", mediumStarRepoCount);
        result.put("highStarRepoCount", highStarRepoCount);
        return result;
    }

    // 获取最常用语言种类数
    private int getMostUsedLanguageTypeCount(String targetUser) throws IOException {
        Set<String> targetLanguages = new HashSet<>();
        targetLanguages.add("Java");
        targetLanguages.add("Python");
        targetLanguages.add("Go");

        Set<String> foundLanguages = new HashSet<>();
        int page = 1;

        while (page <= MAX_PAGE) {
            String currentToken = tokenManager.getCurrentUsingToken(GITHUB_PLATFORM_TYPE);
            String repoUrl = String.format(
                    "%susers/%s/repos?type=owner&page=%d&per_page=%d",
                    GITHUB_API_ROOT, targetUser, page, PER_PAGE
            );
            HttpGet request = createAuthRequest(repoUrl, BASE_REQUEST_INTERVAL, currentToken);

            try (CloseableHttpResponse response = httpClient.execute(request)) {
                totalRequestCount.incrementAndGet();
                tokenManager.incrementApiCallCount(GITHUB_PLATFORM_TYPE);
                printRequestProgress();
                int statusCode = response.getStatusLine().getStatusCode();

                if (statusCode == 401 || statusCode == 403) {
                    tokenManager.checkAndSwitchTokenAfterRepo(GITHUB_PLATFORM_TYPE);
                    page++;
                    continue;
                }
                if (statusCode != 200) {
                    page++;
                    continue;
                }

                String responseBody = EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                JSONArray repos = JSON.parseArray(responseBody);
                if (repos.isEmpty()) {
                    break;
                }

                for (int i = 0; i < repos.size(); i++) {
                    JSONObject repo = repos.getJSONObject(i);
                    String language = repo.getString("language");
                    if (language != null && !language.trim().isEmpty() && targetLanguages.contains(language.trim())) {
                        foundLanguages.add(language.trim());
                    }
                }
                page++;
            } catch (Exception e) {
                System.err.println("⚠️ 语言种类统计查询异常：" + e.getMessage());
                page++;
                continue;
            }
        }

        return foundLanguages.size();
    }

    private HttpGet createAuthRequest(String url, long interval, String currentToken) {
        if (interval > 0) {
            try {
                TimeUnit.MILLISECONDS.sleep(interval);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.err.println("请求间隔中断：" + e.getMessage());
            }
        }

        HttpGet request = new HttpGet(url);
        if (currentToken != null && !currentToken.trim().isEmpty()) {
            request.addHeader("Authorization", "Bearer " + currentToken.trim());
        } else {
            System.err.println("警告：当前Token为空，将发起未认证请求（可能触发严格限流）");
        }
        request.addHeader("User-Agent", "GitHub Stats Service (Java)");
        request.addHeader("Accept", "application/vnd.github.v3+json");
        return request;
    }

    private void printRequestProgress() {
        int count = totalRequestCount.get();
        if (count % PROGRESS_THRESHOLD == 0) {
            System.out.println(String.format("🔄 已调用 API %d 次", count));
        }
    }

    private Map<String, Integer> getEmptyResult() {
        Map<String, Integer> emptyResult = new HashMap<>();
        emptyResult.put("mergedPrCount", 0);
        emptyResult.put("commitCount", 0);
        emptyResult.put("addedLines", 0);
        emptyResult.put("deletedLines", 0);
        emptyResult.put("reviewOthersPrCount", 0);
        emptyResult.put("reviewApprovedCount", 0);
        emptyResult.put("validIssueCount", 0);
        emptyResult.put("solvedIssueCount", 0);
        emptyResult.put("repoStarTotalCount", 0);
        emptyResult.put("mediumStarRepoCount", 0);
        emptyResult.put("highStarRepoCount", 0);
        emptyResult.put("mostUsedLanguageTypeCount", 0);
        return emptyResult;
    }

    @Override
    public String getPlatform() {
        return "github";
    }

    public void setTokenManager(TokenManager tokenManager) {
        this.tokenManager = tokenManager;
    }
}