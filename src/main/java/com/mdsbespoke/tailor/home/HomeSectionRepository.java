package com.mdsbespoke.tailor.home;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface HomeSectionRepository extends JpaRepository<HomeSection, UUID> {

    List<HomeSection> findAllByOrderBySortOrderAscCreatedAtAsc();

    List<HomeSection> findAllByActiveTrueOrderBySortOrderAscCreatedAtAsc();
}
