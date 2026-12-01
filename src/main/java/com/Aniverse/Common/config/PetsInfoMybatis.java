package com.Aniverse.Common.config;

import javax.sql.DataSource;
import java.util.ArrayList;
import java.util.Arrays;
import org.springframework.core.io.Resource;

import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.SqlSessionTemplate;
import org.mybatis.spring.annotation.MapperScan;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.PlatformTransactionManager;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

@Configuration
@MapperScan(basePackages = {"com.Aniverse.Common.mapper.Pets", "com.Aniverse.Common.mapper.health",
        "com.Aniverse.Common.mapper.hospital"}, sqlSessionFactoryRef = "petsSqlSessionFactory")
public class PetsInfoMybatis {
	

    @Bean
    @ConfigurationProperties(prefix = "spring.datasource.pets.hikari")
    public HikariConfig petsHikariConfig() {
        return new HikariConfig();
    }

    @Bean(name = "petsDataSource")
    public DataSource petsDataSource() {
        return new HikariDataSource(petsHikariConfig());
    }

    @Bean(name = "petsTransactionManager")
    public PlatformTransactionManager petsTransactionManager(
            @Qualifier("petsDataSource") DataSource dataSource) {
        return new DataSourceTransactionManager(dataSource);
    }

    @Bean(name = "petsSqlSessionFactory")
    public SqlSessionFactory petsSqlSessionFactory(
            @Qualifier("petsDataSource") DataSource dataSource,
            ApplicationContext applicationContext) throws Exception {

        SqlSessionFactoryBean sqlSessionFactoryBean = new SqlSessionFactoryBean();
        sqlSessionFactoryBean.setDataSource(dataSource);
        sqlSessionFactoryBean.setTypeHandlersPackage("com.Aniverse.Common.config.typehandler");

        ArrayList<Resource> mapperResources = new ArrayList<>();
        for (String domain : new String[] {"pets", "health", "hospital"}) {
            mapperResources.addAll(Arrays.asList(applicationContext.getResources("classpath:/mappers/" + domain + "/*.xml")));
        }
        sqlSessionFactoryBean.setMapperLocations(mapperResources.toArray(Resource[]::new));

        return sqlSessionFactoryBean.getObject();
    }

    @Bean(name = "petsSessionTemplate")
    public SqlSessionTemplate petsSqlSessionTemplate(
            @Qualifier("petsSqlSessionFactory") SqlSessionFactory sqlSessionFactory) {

        return new SqlSessionTemplate(sqlSessionFactory);
    }

}
