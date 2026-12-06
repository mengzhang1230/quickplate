package com.laioffer.onlineorder;


import com.laioffer.onlineorder.entity.RestaurantEntity;
import com.laioffer.onlineorder.model.RestaurantDto;
import com.laioffer.onlineorder.repository.MenuItemRepository;
import com.laioffer.onlineorder.repository.RestaurantRepository;
import com.laioffer.onlineorder.service.RestaurantService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;


import java.util.List;


import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;


@ExtendWith(MockitoExtension.class)
public class RestaurantServiceTests {


    @Mock
    private RestaurantRepository restaurantRepository;


    @Mock
    private MenuItemRepository menuItemRepository;


    private RestaurantService restaurantService;


    @BeforeEach
    void setup() {
        restaurantService = new RestaurantService(restaurantRepository, menuItemRepository);
    }


    @Test
    void getRestaurantList_shouldReturnRestaurantsWithoutLoadingMenuItems() {
        Mockito.when(restaurantRepository.findAll()).thenReturn(List.of(
                new RestaurantEntity(1L, "Burger King", "addr 1", "111", "img1"),
                new RestaurantEntity(2L, "Tofu House", "addr 2", "222", "img2")
        ));


        List<RestaurantDto> result = restaurantService.getRestaurantList();


        assertEquals(2, result.size());
        assertEquals(1L, result.get(0).id());
        assertEquals("Tofu House", result.get(1).name());
        assertNull(result.get(0).menuItems());
        // 关键：首页列表不应该去查菜品表
        Mockito.verifyNoInteractions(menuItemRepository);
    }
}
