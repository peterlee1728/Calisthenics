package com.calisthenics.calisthenics_backend_common.repository;

import com.calisthenics.calisthenics_backend_common.entity.CalisthenicsClass;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClassRepository extends JpaRepository<CalisthenicsClass, Integer> {

    /**
     * Classes with the given status, for the admin list filter.
     */
    List<CalisthenicsClass> findByStatus(CalisthenicsClass.Status status, Sort sort);
}
