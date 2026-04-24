package com.mall.config;

import com.mall.entity.Product;
import com.mall.entity.User;
import com.mall.repository.ProductRepository;
import com.mall.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final ProductRepository productRepository;
    private final UserRepository userRepository;

    public DataInitializer(ProductRepository productRepository, UserRepository userRepository) {
        this.productRepository = productRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        // 初始化用户
        if (userRepository.count() == 0) {
            userRepository.saveAll(List.of(
                    new User("admin", "123456", "ADMIN"),
                    new User("user", "123456", "USER")
            ));
            System.out.println(">>> 已初始化 2 个测试账号（admin/user，密码均为 123456）");
        }

        // 初始化图书
        if (productRepository.count() == 0) {
            List<Product> books = List.of(
                    new Product(
                            "深入理解Java虚拟机（第3版）",
                            "周志明经典著作，全面解析JVM核心技术：内存模型、垃圾回收、类加载机制、性能调优等。适合Java进阶开发者阅读。",
                            new BigDecimal("129.00"), 50,
                            "/images/jvm.jpg", "计算机科学", 97.5,
                            "Java,JVM,性能优化,后端开发"
                    ),
                    new Product(
                            "算法导论（第4版）",
                            "MIT经典教材，涵盖排序、图论、动态规划等核心算法。程序员必读的算法圣经，理论与实践结合。",
                            new BigDecimal("198.00"), 30,
                            "/images/algorithms.jpg", "计算机科学", 94.2,
                            "算法,数据结构,编程基础,面试"
                    ),
                    new Product(
                            "活着",
                            "余华代表作，讲述了一个人历经磨难的一生。中国当代文学不可逾越的经典，感动千万读者的生命之书。",
                            new BigDecimal("39.00"), 100,
                            "/images/living.jpg", "文学小说", 96.8,
                            "文学,经典,人生,余华"
                    ),
                    new Product(
                            "三体：全三册",
                            "刘慈欣科幻巨著，雨果奖获奖作品。讲述地球文明与三体文明的星际战争，中国科幻文学的里程碑。",
                            new BigDecimal("168.00"), 80,
                            "/images/threebody.jpg", "科幻小说", 95.1,
                            "科幻,刘慈欣,雨果奖,星际"
                    ),
                    new Product(
                            "Python编程：从入门到实践（第3版）",
                            "零基础学Python的最佳选择，涵盖基础语法、项目实战、数据分析等内容。配套练习丰富，适合自学。",
                            new BigDecimal("89.00"), 120,
                            "/images/python.jpg", "计算机科学", 88.5,
                            "Python,入门,数据分析,编程"
                    )
            );

            productRepository.saveAll(books);
            System.out.println(">>> 已初始化 5 本测试图书数据");
        }
    }
}
