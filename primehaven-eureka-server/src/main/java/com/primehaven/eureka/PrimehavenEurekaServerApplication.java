//package com.primehaven.eureka;
//
//import org.springframework.boot.SpringApplication;
//import org.springframework.boot.autoconfigure.SpringBootApplication;
//
//@SpringBootApplication
//public class PrimehavenEurekaServerApplication {
//
//	public static void main(String[] args) {
//		SpringApplication.run(PrimehavenEurekaServerApplication.class, args);
//	}
//
//}
package com.primehaven.eureka;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.netflix.eureka.server.EnableEurekaServer;

@EnableEurekaServer
@SpringBootApplication
public class PrimehavenEurekaServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(PrimehavenEurekaServerApplication.class, args);
    }
}
