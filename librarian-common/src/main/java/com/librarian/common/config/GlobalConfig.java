package com.librarian.common.config;

import cn.hutool.core.io.FileUtil;

import java.io.File;
import java.util.List;

public class GlobalConfig {
    public static final String BannerName = "banner.txt";

    public static final String CacheDirName = "__cache";

    public static final File DefaultFixSpace = FileUtil.file(System.getProperty("user.dir") + File.separator + "fixspace");

    public static final String CONFIGURATION_FILE_NAME = "application.properties";

    public static final String BEFORE_UPGRADE_DEPENDENCY_TREE_FILE_NAME = "target" + File.separator + "before-upgrade" + File.separator + "dependency-tree.txt";

    public static final String AFTER_UPGRADE_DEPENDENCY_TREE_FILE_NAME = "target" + File.separator + "after-upgrade" + File.separator + "dependency-tree.txt";

    public static final String BEFORE_UPGRADE_CLASSPATH_FILE_NAME = "target" + File.separator + "before-upgrade" + File.separator + "classpath.txt";

    public static final String AFTER_UPGRADE_CLASSPATH_FILE_NAME = "target" + File.separator + "after-upgrade" + File.separator + "classpath.txt";

    private static List<Long> filteredErrorHashList;

    public static void setFilteredErrorHashList(List<Long> filteredErrorHashList) {
        GlobalConfig.filteredErrorHashList = filteredErrorHashList;
    }

    public static List<Long> getFilteredErrorHashList() {
        return filteredErrorHashList;
    }
}
