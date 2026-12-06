package com.laioffer.onlineorder;

import com.laioffer.onlineorder.integration.IntegrationTestBase;
import org.junit.jupiter.api.Test;

// 继承 IntegrationTestBase，用 Testcontainers 的临时数据库启动，不再依赖本机正在运行的 Postgres
class OnlineOrderApplicationTests extends IntegrationTestBase {

    @Test
    void contextLoads() {
    }

}
