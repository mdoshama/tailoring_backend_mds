package com.mdsbespoke.tailor.catalogue;

import com.mdsbespoke.tailor.catalogue.CatalogueDtos.MakingPriceInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.MakingPriceView;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.TrimInput;
import com.mdsbespoke.tailor.catalogue.CatalogueDtos.TrimView;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.MakingPriceRepository;
import com.mdsbespoke.tailor.catalogue.CatalogueRepositories.TrimRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Staff-side pricing rules (making charges per construction) and trims (thread colours). */
@Service
@Transactional
public class PricingAdminService {

    private final MakingPriceRepository making;
    private final TrimRepository trims;

    public PricingAdminService(MakingPriceRepository making, TrimRepository trims) {
        this.making = making;
        this.trims = trims;
    }

    @Transactional(readOnly = true)
    public List<MakingPriceView> listMaking() {
        return making.findAllByOrderByGarmentAscSortOrderAsc().stream().map(CatalogueMapper::view).toList();
    }

    public MakingPriceView createMaking(MakingPriceInput in) {
        MakingPrice m = new MakingPrice();
        apply(m, in);
        return CatalogueMapper.view(making.saveAndFlush(m));
    }

    public MakingPriceView updateMaking(UUID id, MakingPriceInput in) {
        MakingPrice m = making.findById(id).orElseThrow(PricingAdminService::notFound);
        apply(m, in);
        return CatalogueMapper.view(making.saveAndFlush(m));
    }

    public void deleteMaking(UUID id) {
        making.delete(making.findById(id).orElseThrow(PricingAdminService::notFound));
    }

    private static void apply(MakingPrice m, MakingPriceInput in) {
        m.setGarment(in.garment());
        m.setConstruction(in.construction());
        m.setMakingPrice(in.makingPrice());
        m.setClothMetres(in.clothMetres());
        m.setLiningMetres(in.liningMetres());
        m.setDescription(in.description() == null || in.description().isBlank() ? null : in.description().trim());
        m.setActive(in.active());
        m.setSortOrder(in.sortOrder());
    }

    @Transactional(readOnly = true)
    public List<TrimView> listTrims() {
        return trims.findAllByOrderByKindAscSortOrderAscNameAsc().stream().map(CatalogueMapper::view).toList();
    }

    public TrimView createTrim(TrimInput in) {
        Trim t = new Trim();
        apply(t, in);
        return CatalogueMapper.view(trims.saveAndFlush(t));
    }

    public TrimView updateTrim(UUID id, TrimInput in) {
        Trim t = trims.findById(id).orElseThrow(PricingAdminService::notFound);
        apply(t, in);
        return CatalogueMapper.view(trims.saveAndFlush(t));
    }

    public void deleteTrim(UUID id) {
        trims.delete(trims.findById(id).orElseThrow(PricingAdminService::notFound));
    }

    private static void apply(Trim t, TrimInput in) {
        t.setKind(in.kind());
        t.setName(in.name().trim());
        t.setColour(in.colour().toLowerCase());
        t.setPrice(in.price());
        t.setActive(in.active());
        t.setSortOrder(in.sortOrder());
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Item not found.");
    }
}
