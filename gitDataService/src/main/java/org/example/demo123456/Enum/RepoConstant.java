package org.example.demo123456.Enum;

public class RepoConstant {
    // 平台类型
    public enum PlatformType {
        PLATFORM_GITEE(1, "Gitee"),
        PLATFORM_GITHUB(2, "GitHub");

        private final Integer code;
        private final String name;

        PlatformType(Integer code, String name) {
            this.code = code;
            this.name = name;
        }

        public Integer getCode() {
            return code;
        }

        public String getName() {
            return name;
        }
    }

    // 仓库类型
    public enum RepoType {
        REPO_TYPE_SELF(1, "自建仓库"),
        REPO_TYPE_NON_SELF(2, "非自建仓库");

        private final Integer code;
        private final String name;

        RepoType(Integer code, String name) {
            this.code = code;
            this.name = name;
        }

        public Integer getCode() {
            return code;
        }

        public String getName() {
            return name;
        }
    }
}
