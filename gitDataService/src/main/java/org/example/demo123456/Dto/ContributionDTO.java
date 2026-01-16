package org.example.demo123456.Dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 贡献数据DTO
 */

public class ContributionDTO {
    @JsonProperty("prMergedCount")
    private Integer prMergedCount; //pr合并数
    @JsonProperty("codeCommitCount")
    private Integer codeCommitCount;//代码提交次数
    @JsonProperty("codeAddLines")
    private Integer codeAddLines; //代码新增行数
    @JsonProperty("codeDeleteLines")
    private Integer codeDeleteLines;//代码删除行数
    @JsonProperty("prReviewCount")
    private Integer prReviewCount;//参与他人pr评审数
    @JsonProperty("reviewAdoptCount")
    private Integer reviewAdoptCount;//评审意见被采纳数
    @JsonProperty("validIssueCount")
    private Integer validIssueCount;      // 有效发起议题数
    @JsonProperty("solvedIssueCount")
    private Integer solvedIssueCount;     // 议题被解决数
    @JsonProperty("repoStarTotalCount")
    private Integer repoStarTotalCount;   // 个人公开仓库星标总数
    @JsonProperty("mediumStarRepoCount")
    private Integer mediumStarRepoCount;  // 星标50-100仓库数
    @JsonProperty("highStarRepoCount")
    private Integer highStarRepoCount;    // 星标≥100仓库数
    @JsonProperty("mostUsedLanguageTypeCount")
    private Integer mostUsedLanguageTypeCount; // 最常用语言种类数

    public ContributionDTO() {
    }

    public ContributionDTO(Integer prMergedCount, Integer codeCommitCount, Integer codeAddLines, Integer codeDeleteLines, Integer prReviewCount, Integer reviewAdoptCount, Integer validIssueCount, Integer solvedIssueCount, Integer repoStarTotalCount, Integer mediumStarRepoCount, Integer highStarRepoCount, Integer mostUsedLanguageTypeCount) {
        this.prMergedCount = prMergedCount;
        this.codeCommitCount = codeCommitCount;
        this.codeAddLines = codeAddLines;
        this.codeDeleteLines = codeDeleteLines;
        this.prReviewCount = prReviewCount;
        this.reviewAdoptCount = reviewAdoptCount;
        this.validIssueCount = validIssueCount;
        this.solvedIssueCount = solvedIssueCount;
        this.repoStarTotalCount = repoStarTotalCount;
        this.mediumStarRepoCount = mediumStarRepoCount;
        this.highStarRepoCount = highStarRepoCount;
        this.mostUsedLanguageTypeCount = mostUsedLanguageTypeCount;
    }

    public Integer getPrMergedCount() {
        return prMergedCount;
    }

    public void setPrMergedCount(Integer prMergedCount) {
        this.prMergedCount = prMergedCount;
    }

    public Integer getCodeCommitCount() {
        return codeCommitCount;
    }

    public void setCodeCommitCount(Integer codeCommitCount) {
        this.codeCommitCount = codeCommitCount;
    }

    public Integer getCodeAddLines() {
        return codeAddLines;
    }

    public void setCodeAddLines(Integer codeAddLines) {
        this.codeAddLines = codeAddLines;
    }

    public Integer getCodeDeleteLines() {
        return codeDeleteLines;
    }

    public void setCodeDeleteLines(Integer codeDeleteLines) {
        this.codeDeleteLines = codeDeleteLines;
    }

    public Integer getPrReviewCount() {
        return prReviewCount;
    }

    public void setPrReviewCount(Integer prReviewCount) {
        this.prReviewCount = prReviewCount;
    }

    public Integer getReviewAdoptCount() {
        return reviewAdoptCount;
    }

    public void setReviewAdoptCount(Integer reviewAdoptCount) {
        this.reviewAdoptCount = reviewAdoptCount;
    }

    public Integer getValidIssueCount() {
        return validIssueCount;
    }

    public void setValidIssueCount(Integer validIssueCount) {
        this.validIssueCount = validIssueCount;
    }

    public Integer getSolvedIssueCount() {
        return solvedIssueCount;
    }

    public void setSolvedIssueCount(Integer solvedIssueCount) {
        this.solvedIssueCount = solvedIssueCount;
    }

    public Integer getRepoStarTotalCount() {
        return repoStarTotalCount;
    }

    public void setRepoStarTotalCount(Integer repoStarTotalCount) {
        this.repoStarTotalCount = repoStarTotalCount;
    }

    public Integer getMediumStarRepoCount() {
        return mediumStarRepoCount;
    }

    public void setMediumStarRepoCount(Integer mediumStarRepoCount) {
        this.mediumStarRepoCount = mediumStarRepoCount;
    }

    public Integer getHighStarRepoCount() {
        return highStarRepoCount;
    }

    public void setHighStarRepoCount(Integer highStarRepoCount) {
        this.highStarRepoCount = highStarRepoCount;
    }

    public Integer getMostUsedLanguageTypeCount() {
        return mostUsedLanguageTypeCount;
    }

    public void setMostUsedLanguageTypeCount(Integer mostUsedLanguageTypeCount) {
        this.mostUsedLanguageTypeCount = mostUsedLanguageTypeCount;
    }
}