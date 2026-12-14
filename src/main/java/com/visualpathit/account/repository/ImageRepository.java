package com.visualpathit.account.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.visualpathit.account.model.Image;

public interface ImageRepository extends JpaRepository<Image, Long> {
}
