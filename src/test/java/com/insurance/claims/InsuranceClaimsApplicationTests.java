package com.insurance.claims;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class InsuranceClaimsApplicationTests {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void contextLoads() {
    }

    @Test
    void liquibaseCreatesInitialApplicationInfo() {
        Integer count = jdbcTemplate.queryForObject(
            "select count(*) from application_info where application_name = 'insurance-claims'",
            Integer.class);
        assertThat(count).isEqualTo(1);
    }

    @Test
    void liquibaseCreatesClaimsTable() {
        Integer count = jdbcTemplate.queryForObject("select count(*) from claims", Integer.class);
        assertThat(count).isZero();
    }
}