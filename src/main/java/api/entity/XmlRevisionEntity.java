package api.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "xml_revisions")
@Data
@NoArgsConstructor
public class XmlRevisionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scenario_id", nullable = false)
    private SimulationScenarioEntity scenario;

    @Enumerated(EnumType.STRING)
    @Column(name = "xml_type", nullable = false, length = 16)
    private XmlType xmlType;

    @Column(name = "version_number", nullable = false)
    private long versionNumber;

    @Lob
    @Column(name = "xml_snapshot", columnDefinition = "TEXT", nullable = false)
    private String xmlSnapshot;

    @Column(name = "changed_by")
    private String changedBy;

    @Column(name = "change_comment")
    private String changeComment;

    @CreationTimestamp
    @Column(name = "changed_at", nullable = false, updatable = false)
    private LocalDateTime changedAt;
}