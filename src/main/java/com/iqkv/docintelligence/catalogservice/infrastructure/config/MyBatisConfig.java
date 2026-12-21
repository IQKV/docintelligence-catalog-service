package com.iqkv.docintelligence.catalogservice.infrastructure.config;

import java.util.UUID;
import javax.sql.DataSource;

import com.iqkv.foundation.mybatis.util.PgVectorTypeHandler;
import com.iqkv.foundation.mybatis.util.StringArrayTypeHandler;
import com.iqkv.foundation.mybatis.util.UuidTypeHandler;
import com.iqkv.foundation.tenancy.MyBatisSchemaInterceptor;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.session.SqlSessionFactory;
import org.mybatis.spring.SqlSessionFactoryBean;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

/**
 * MyBatis configuration: registers the schema interceptor and configures mapper locations.
 */
@Configuration
@MapperScan(
    basePackages = {
        "com.iqkv.docintelligence.venue",
        "com.iqkv.docintelligence.catalogservice.venueask"
    },
    annotationClass = Mapper.class
)
public class MyBatisConfig {

  @Bean
  public SqlSessionFactory sqlSessionFactory(final DataSource dataSource) throws Exception {
    final SqlSessionFactoryBean factory = new SqlSessionFactoryBean();
    factory.setDataSource(dataSource);
    factory.setMapperLocations(
        new PathMatchingResourcePatternResolver()
            .getResources("classpath*:mappers/**/*.xml")
    );

    final org.apache.ibatis.session.Configuration config =
        new org.apache.ibatis.session.Configuration();
    config.setMapUnderscoreToCamelCase(true);
    config.addInterceptor(new MyBatisSchemaInterceptor());
    config.getTypeHandlerRegistry().register(UUID.class, UuidTypeHandler.class);
    config.getTypeHandlerRegistry().register(float[].class, PgVectorTypeHandler.class);
    config.getTypeHandlerRegistry().register(java.util.List.class, StringArrayTypeHandler.class);
    factory.setConfiguration(config);

    return factory.getObject();
  }
}
