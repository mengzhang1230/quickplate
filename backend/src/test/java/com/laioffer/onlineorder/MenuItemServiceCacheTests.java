package com.laioffer.onlineorder;


import com.laioffer.onlineorder.entity.MenuItemEntity;
import com.laioffer.onlineorder.repository.MenuItemRepository;
import com.laioffer.onlineorder.service.MenuItemService;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;


import java.util.List;


import static org.junit.jupiter.api.Assertions.assertEquals;


// 只启动缓存相关的最小 Spring 上下文，不需要数据库
@SpringJUnitConfig(MenuItemServiceCacheTests.CacheTestConfig.class)
class MenuItemServiceCacheTests {


    @Configuration
    @EnableCaching
    static class CacheTestConfig {


        @Bean
        MenuItemRepository menuItemRepository() {
            return Mockito.mock(MenuItemRepository.class);
        }


        @Bean
        MenuItemService menuItemService(MenuItemRepository menuItemRepository) {
            return new MenuItemService(menuItemRepository);
        }


        @Bean
        CacheManager cacheManager() {
            CaffeineCacheManager manager = new CaffeineCacheManager("menu");
            manager.setCaffeine(Caffeine.newBuilder().recordStats());
            return manager;
        }
    }


    @Autowired
    private MenuItemService menuItemService;


    @Autowired
    private MenuItemRepository menuItemRepository;


    @Autowired
    private CacheManager cacheManager;


    @BeforeEach
    void setup() {
        Mockito.reset(menuItemRepository);
        cacheManager.getCache("menu").clear();
        Mockito.when(menuItemRepository.getByRestaurantId(1L))
                .thenReturn(List.of(new MenuItemEntity(10L, 1L, "Whopper", "", 6.39, "")));
        Mockito.when(menuItemRepository.getByRestaurantId(2L))
                .thenReturn(List.of(new MenuItemEntity(20L, 2L, "Soft Tofu", "", 17.06, "")));
    }


    @Test
    void getMenuItemsByRestaurantId_repeatedCalls_shouldHitDatabaseOnce() {
        List<MenuItemEntity> first = menuItemService.getMenuItemsByRestaurantId(1L);
        List<MenuItemEntity> second = menuItemService.getMenuItemsByRestaurantId(1L);
        List<MenuItemEntity> third = menuItemService.getMenuItemsByRestaurantId(1L);


        assertEquals(first, second);
        assertEquals(first, third);
        Mockito.verify(menuItemRepository, Mockito.times(1)).getByRestaurantId(1L);
    }


    @Test
    void getMenuItemsByRestaurantId_differentRestaurants_shouldBeCachedSeparately() {
        assertEquals("Whopper", menuItemService.getMenuItemsByRestaurantId(1L).get(0).name());
        assertEquals("Soft Tofu", menuItemService.getMenuItemsByRestaurantId(2L).get(0).name());
        menuItemService.getMenuItemsByRestaurantId(1L);
        menuItemService.getMenuItemsByRestaurantId(2L);


        Mockito.verify(menuItemRepository, Mockito.times(1)).getByRestaurantId(1L);
        Mockito.verify(menuItemRepository, Mockito.times(1)).getByRestaurantId(2L);
    }
}
