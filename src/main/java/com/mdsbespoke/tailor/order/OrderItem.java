package com.mdsbespoke.tailor.order;

import com.mdsbespoke.tailor.catalogue.Garment;
import com.mdsbespoke.tailor.common.persistence.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * One garment in an order: its design, measurements and bill, all as snapshots.
 * The same three lists describe a jacket, a shirt or a trouser, so new garments need no new tables.
 */
@Getter
@Setter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "order_item")
public class OrderItem extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(name = "line_no", nullable = false)
    private int lineNo;

    @Enumerated(EnumType.STRING)
    @Column(name = "garment", nullable = false, length = 16)
    private Garment garment;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(name = "measurement_mode", nullable = false, length = 12)
    private MeasurementMode measurementMode;

    @Enumerated(EnumType.STRING)
    @Column(name = "measurement_unit", nullable = false, length = 4)
    private LengthUnit measurementUnit;

    @Column(name = "total", nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    /** The cloth this garment is cut from, and how many metres it takes (times the quantity). For stock. */
    @Column(name = "fabric_id")
    private UUID fabricId;

    @Column(name = "cloth_metres", precision = 8, scale = 2)
    private BigDecimal clothMetres;

    /** The lining, and its metres, when the garment has one. */
    @Column(name = "lining_id")
    private UUID liningId;

    @Column(name = "lining_metres", precision = 8, scale = 2)
    private BigDecimal liningMetres;

    @ElementCollection
    @CollectionTable(name = "order_item_option", joinColumns = @JoinColumn(name = "item_id"))
    @OrderColumn(name = "line_no")
    private List<OrderOption> options = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "order_item_measurement", joinColumns = @JoinColumn(name = "item_id"))
    @OrderColumn(name = "line_no")
    private List<OrderMeasurement> measurements = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "order_item_price_line", joinColumns = @JoinColumn(name = "item_id"))
    @OrderColumn(name = "line_no")
    private List<OrderPriceLine> priceLines = new ArrayList<>();

    OrderItem(CustomerOrder order, int lineNo) {
        this.order = order;
        this.lineNo = lineNo;
    }
}
