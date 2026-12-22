package com.atelier.community;

import org.apache.ibatis.annotations.Mapper;

@Mapper
interface DemoMapper {
    String findDemoNickname();
}
