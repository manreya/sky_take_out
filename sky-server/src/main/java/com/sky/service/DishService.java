package com.sky.service;

import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;


public interface DishService {
    Result page(DishPageQueryDTO dishPageQueryDTO);

    Result add(DishDTO dishDTO);
}
