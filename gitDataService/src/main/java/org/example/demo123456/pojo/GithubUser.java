package org.example.demo123456.pojo;

import com.baomidou.mybatisplus.annotation.TableName;

import org.example.demo123456.Service.PlatformUser;

import java.util.Date;

/**
 * GitHub用户表实体类
 * 对应表：github_user
 */

@TableName("github_user")
public class GithubUser implements PlatformUser {
    /**
     * 主键ID
     */
    private Long id;

    /**
     * GitHub目标用户名（贡献者用户名）
     */
    private String targetUsername;

    /**
     * GitHub业务过期时间（用于定时任务筛选过期用户）
     */
    private Date businessExpireTime;

    /**
     * 数据入库时间
     */
    private Date createTime;

    /**
     * 数据最后更新时间
     */
    private Date updateTime;

    public GithubUser(Long id, String targetUsername, Date businessExpireTime, Date createTime, Date updateTime) {
        this.id = id;
        this.targetUsername = targetUsername;
        this.businessExpireTime = businessExpireTime;
        this.createTime = createTime;
        this.updateTime = updateTime;
    }

    public GithubUser() {
    }

    // ========== 手动实现 PlatformUser 接口的所有方法 ==========
    @Override
    public Long getId() {
        return this.id;
    }

    @Override
    public String getTargetUsername() {
        return this.targetUsername;
    }

    @Override
    public Date getBusinessExpireTime() {
        return this.businessExpireTime;
    }

    @Override
    public void setBusinessExpireTime(Date businessExpireTime) {
        this.businessExpireTime = businessExpireTime;
    }
}