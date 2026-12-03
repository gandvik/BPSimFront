package api.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "simulation_jobs")
@Data
@NoArgsConstructor
public class SimulationJobEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "scenario_id", nullable = false)
    private SimulationScenarioEntity scenario;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SimulationStatus status = SimulationStatus.QUEUED;

    @Column(name = "results_json", columnDefinition = "TEXT")
    private String resultsJson;

    @Lob
    @Column(name = "result_message")
    private String resultMessage;

    @Lob
    @Column(name = "error_message")
    private String errorMessage;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "finished_at")
    private LocalDateTime finishedAt;

    public SimulationJobEntity(SimulationScenarioEntity simulationModel, String resultMessage, String errorMessage, LocalDateTime createdAt) {
        this.scenario = simulationModel;
        this.resultMessage = resultMessage;
        this.errorMessage = errorMessage;
        this.createdAt = createdAt;
    }

    public SimulationJobEntity(SimulationScenarioEntity simulationModel, SimulationStatus status) {
        this.scenario = simulationModel;
        this.status = status;
    }
}
