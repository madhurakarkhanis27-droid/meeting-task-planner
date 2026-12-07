package com.meetingtaskpanner_backend.repository;

import com.meetingtaskpanner_backend.entity.IpAddress;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IpAddressRepository extends JpaRepository<IpAddress, Long> {
}
