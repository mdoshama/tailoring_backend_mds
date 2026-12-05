package com.mdsbespoke.tailor.home;

import com.mdsbespoke.tailor.home.HomeDtos.SectionInput;
import com.mdsbespoke.tailor.home.HomeDtos.SectionView;
import com.mdsbespoke.tailor.media.Media;
import com.mdsbespoke.tailor.media.MediaRepository;
import com.mdsbespoke.tailor.media.MediaService;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** The customer home page as staff have written it: sections with words, buttons and a picture each. */
@Service
@Transactional
public class HomeService {

    private final HomeSectionRepository sections;
    private final MediaService media;
    private final MediaRepository pictures;

    public HomeService(HomeSectionRepository sections, MediaService media, MediaRepository pictures) {
        this.sections = sections;
        this.media = media;
        this.pictures = pictures;
    }

    @Transactional(readOnly = true)
    public List<SectionView> listAll() {
        return views(sections.findAllByOrderBySortOrderAscCreatedAtAsc());
    }

    /** Only what is switched on. */
    @Transactional(readOnly = true)
    public List<SectionView> listPublic() {
        return views(sections.findAllByActiveTrueOrderBySortOrderAscCreatedAtAsc());
    }

    public SectionView create(SectionInput in) {
        HomeSection section = HomeSection.blank();
        apply(section, in, null);
        return view(sections.saveAndFlush(section));
    }

    public SectionView update(UUID id, SectionInput in) {
        HomeSection section = sections.findById(id).orElseThrow(HomeService::notFound);
        UUID oldImage = section.getImageId();
        apply(section, in, oldImage);
        HomeSection saved = sections.saveAndFlush(section);
        if (oldImage != null && !oldImage.equals(saved.getImageId())) {
            media.delete(oldImage);
        }
        return view(saved);
    }

    public void delete(UUID id) {
        HomeSection section = sections.findById(id).orElseThrow(HomeService::notFound);
        UUID image = section.getImageId();
        sections.delete(section);
        sections.flush();
        media.delete(image);
    }

    private void apply(HomeSection s, SectionInput in, UUID currentImage) {
        String primaryLabel = blankToNull(in.primaryLabel());
        String primaryLink = link(in.primaryLink());
        String secondaryLabel = blankToNull(in.secondaryLabel());
        String secondaryLink = link(in.secondaryLink());
        if ((primaryLabel == null) != (primaryLink == null) || (secondaryLabel == null) != (secondaryLink == null)) {
            throw unprocessable("A button needs both its words and the page it opens.");
        }
        UUID image = in.imageId();
        if (image != null && !Objects.equals(image, currentImage) && !media.exists(image)) {
            throw unprocessable("That picture was not found. Upload it again.");
        }
        if (in.active() && in.layout() == HomeLayout.HERO && image == null) {
            throw unprocessable("The opening picture needs a photo before it can be switched on.");
        }
        if (in.active() && in.layout() == HomeLayout.SLIDE && image == null) {
            throw unprocessable("A sliding banner needs a photo before it can be switched on.");
        }
        s.setLayout(in.layout());
        s.setEyebrow(blankToNull(in.eyebrow()));
        s.setTitle(in.title().trim());
        s.setBody(blankToNull(in.body()));
        s.setPrimaryLabel(primaryLabel);
        s.setPrimaryLink(primaryLink);
        s.setSecondaryLabel(secondaryLabel);
        s.setSecondaryLink(secondaryLink);
        s.setImageId(image);
        s.setImageAlt(blankToNull(in.imageAlt()));
        s.setTextColour(in.textColour() == null ? HomeText.DARK : in.textColour());
        s.setActive(in.active());
        s.setSortOrder(in.sortOrder());
    }

    private static String link(String raw) {
        String link = HomeLinks.normalise(raw);
        if (link != null && !HomeLinks.allowed(link)) {
            throw unprocessable("A button can only open a page of this site. Write it like /design/suit or /contact.");
        }
        return link;
    }

    private List<SectionView> views(List<HomeSection> list) {
        List<UUID> ids = list.stream().map(HomeSection::getImageId).filter(Objects::nonNull).toList();
        Map<UUID, Media> byId = pictures.findAllById(ids).stream().collect(Collectors.toMap(Media::getId, Function.identity()));
        return list.stream().map(s -> view(s, byId.get(s.getImageId()))).toList();
    }

    private SectionView view(HomeSection s) {
        return view(s, s.getImageId() == null ? null : pictures.findById(s.getImageId()).orElse(null));
    }

    private static SectionView view(HomeSection s, Media picture) {
        String url = s.getImageId() == null ? null : "/api/v1/public/media/" + s.getImageId();
        return new SectionView(s.getId(), s.getLayout(), s.getEyebrow(), s.getTitle(), s.getBody(),
                s.getPrimaryLabel(), s.getPrimaryLink(), s.getSecondaryLabel(), s.getSecondaryLink(),
                s.getImageId(), url, url == null ? null : url + "/thumb",
                picture == null ? null : picture.getWidth(), picture == null ? null : picture.getHeight(),
                s.getImageAlt(), s.getTextColour(), s.isActive(), s.getSortOrder());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static ResponseStatusException unprocessable(String message) {
        return new ResponseStatusException(HttpStatus.UNPROCESSABLE_CONTENT, message);
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "That section no longer exists.");
    }
}
