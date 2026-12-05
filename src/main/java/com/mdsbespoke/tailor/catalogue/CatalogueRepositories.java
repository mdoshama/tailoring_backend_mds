package com.mdsbespoke.tailor.catalogue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Repositories for the catalogue tables, kept together because each is tiny. */
public final class CatalogueRepositories {

    private CatalogueRepositories() {
    }

    public interface BrandRepository extends JpaRepository<FabricBrand, UUID> {
        List<FabricBrand> findAllByOrderBySortOrderAscNameAsc();

        List<FabricBrand> findAllByActiveTrueOrderBySortOrderAscNameAsc();
    }

    public interface FabricRepository extends JpaRepository<Fabric, UUID> {
        @Query("select f from Fabric f join fetch f.brand b order by b.sortOrder, b.name, f.sortOrder, f.name")
        List<Fabric> findAllWithBrand();

        @Query("select f from Fabric f join fetch f.brand b where f.active = true and b.active = true "
                + "order by b.sortOrder, b.name, f.sortOrder, f.name")
        List<Fabric> findAllPublic();

        boolean existsByBrandId(UUID brandId);
    }

    public interface LiningRepository extends JpaRepository<Lining, UUID> {
        List<Lining> findAllByOrderBySortOrderAscNameAsc();

        List<Lining> findAllByActiveTrueOrderBySortOrderAscNameAsc();
    }

    public interface ButtonRepository extends JpaRepository<ButtonStyle, UUID> {
        List<ButtonStyle> findAllByOrderBySortOrderAscNameAsc();

        List<ButtonStyle> findAllByActiveTrueOrderBySortOrderAscNameAsc();
    }

    public interface MakingPriceRepository extends JpaRepository<MakingPrice, UUID> {
        List<MakingPrice> findAllByOrderByGarmentAscConstructionAsc();

        List<MakingPrice> findAllByActiveTrueOrderByGarmentAscConstructionAsc();

        Optional<MakingPrice> findByGarmentAndConstructionAndActiveTrue(Garment garment, Construction construction);
    }

    public interface MeasurementRepository extends JpaRepository<MeasurementDefinition, UUID> {
        List<MeasurementDefinition> findAllByOrderByGarmentAscSortOrderAscNameAsc();

        List<MeasurementDefinition> findAllByActiveTrueOrderByGarmentAscSortOrderAscNameAsc();

        List<MeasurementDefinition> findAllByGarmentAndActiveTrueOrderBySortOrderAscNameAsc(Garment garment);
    }

    public interface TrimRepository extends JpaRepository<Trim, UUID> {
        List<Trim> findAllByOrderByKindAscSortOrderAscNameAsc();

        List<Trim> findAllByActiveTrueOrderByKindAscSortOrderAscNameAsc();
    }
}
