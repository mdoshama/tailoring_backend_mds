package com.mdsbespoke.tailor.order;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One design choice, e.g. key "lapel", name "Lapel", value "peak", label "Peak".
 * Key and value let the designer reopen the order; name and label are what people read.
 */
@Getter
@Embeddable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
public class OrderOption {

    @Column(name = "option_key", nullable = false, length = 40)
    private String key;

    @Column(name = "option_name", nullable = false, length = 60)
    private String name;

    @Column(name = "option_value", nullable = false, length = 80)
    private String value;

    @Column(name = "value_label", nullable = false, length = 220)
    private String label;

    /** The catalogue item behind the choice when it is stock (cloth, lining, buttons, thread). */
    @Column(name = "reference_id")
    private UUID referenceId;
}
