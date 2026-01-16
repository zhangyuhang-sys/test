package org.example.demo123456.Service.Impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.example.demo123456.Service.UserContributionService;
import org.example.demo123456.mapper.UserContributionMapper;
import org.example.demo123456.Vo.RepoContributionVO;
import org.example.demo123456.pojo.UserContribution;
import org.springframework.stereotype.Service;

import java.util.List;
@Service
public class UserContributionServiceImpl extends ServiceImpl<UserContributionMapper, UserContribution> implements UserContributionService {
    @Resource
    private UserContributionMapper userContributionMapper;

    @Override
    public List<RepoContributionVO> getLatestRepoList(String username, Integer platformType) {
        // 参数非空校验
        if (username == null || username.trim().isEmpty() || platformType == null) {
            return null;
        }
        // 调用Mapper自定义方法查询
        return userContributionMapper.selectLatestRepoListByUsernameAndPlatform(username, platformType);
    }

    @Override
    public RepoContributionVO getLatestRepoDetail(String username, String repoName, Integer platformType) {
        // 参数非空校验
        if (username == null || username.trim().isEmpty()
                || repoName == null || repoName.trim().isEmpty()
                || platformType == null) {
            return null;
        }
        // 调用Mapper自定义方法查询
        return userContributionMapper.selectLatestRepoDataByUsernameAndRepoNameAndPlatform(username, repoName, platformType);
    }
}
