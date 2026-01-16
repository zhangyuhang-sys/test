package org.example.demo123456.Dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 仓库信息DTO
 */

public class RepoDTO {
    @JsonProperty("repoOwner")
    private String repoOwner;
    @JsonProperty("repoName")
    private String repoName;
    @JsonProperty("repoFullName")
    private String repoFullName;

    @Override
    public String toString() {
        return "RepoDTO{" +
                "repoOwner='" + repoOwner + '\'' +
                ", repoName='" + repoName + '\'' +
                ", repoFullName='" + repoFullName + '\'' +
                '}';
    }

    public RepoDTO() {
    }

    public RepoDTO(String repoOwner, String repoName, String repoFullName) {
        this.repoOwner = repoOwner;
        this.repoName = repoName;
        this.repoFullName = repoFullName;
    }

    public String getRepoOwner() {
        return repoOwner;
    }

    public void setRepoOwner(String repoOwner) {
        this.repoOwner = repoOwner;
    }

    public String getRepoName() {
        return repoName;
    }

    public void setRepoName(String repoName) {
        this.repoName = repoName;
    }

    public String getRepoFullName() {
        return repoFullName;
    }

    public void setRepoFullName(String repoFullName) {
        this.repoFullName = repoFullName;
    }
}