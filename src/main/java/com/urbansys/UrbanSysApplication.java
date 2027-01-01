package com.urbansys;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.urbansys.algorithm.disk.DiskEngine;
import com.urbansys.algorithm.filesystem.FileSystemEngine;
import com.urbansys.algorithm.memory.MemoryEngine;
import com.urbansys.algorithm.paging.PagingEngine;
import com.urbansys.service.SimulationLogService;
import com.urbansys.model.Models.*;
import com.urbansys.model.Models.Process;
import javafx.application.Application;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;
import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.function.Consumer;

public class UrbanSysApplication extends Application {
    private final BorderPane root = new BorderPane();
    private final Label title = new Label();
    private final VBox content = new VBox(16);
    private final MemoryEngine memory = new MemoryEngine();
    private final PagingEngine paging = new PagingEngine();
    private final FileSystemEngine files = new FileSystemEngine();
    private final DiskEngine disk = new DiskEngine();
    private final ObjectMapper json = new ObjectMapper();
    private final SimulationLogService simulationLogs = new SimulationLogService();
    private Stage stage;
    private Allocation latestMemory;
    private Paging latestPaging;
    private FileResult latestFiles;
    private DiskSchedule latestDisk;

    @Override public void start(Stage primaryStage) {
        stage = primaryStage;
        root.getStyleClass().add("root");
        VBox sidebar = new VBox(9); sidebar.getStyleClass().add("sidebar");
        Label brand = new Label("◈  UrbanSys"); brand.getStyleClass().add("brand");
        sidebar.getChildren().addAll(brand, new Label("SIMULATE. VISUALIZE. OPTIMIZE."));
        for (String route : List.of("Overview Dashboard", "Memory Management", "Page Replacement", "File Management", "Disk Scheduling", "Algorithm Comparison", "System Logs", "Settings", "About UrbanSys")) {
            Button button = new Button(route); button.setMaxWidth(Double.MAX_VALUE); button.setOnAction(e -> show(route)); sidebar.getChildren().add(button);
        }
        root.setLeft(sidebar);
        VBox main = new VBox(18); main.setPadding(new Insets(26)); title.getStyleClass().add("page-title");
        ScrollPane scroll = new ScrollPane(content); scroll.setFitToWidth(true); scroll.setStyle("-fx-background: transparent; -fx-background-color: transparent;"); VBox.setVgrow(scroll, Priority.ALWAYS);
        main.getChildren().addAll(title, scroll); root.setCenter(main); show("Overview Dashboard");
        Scene scene = new Scene(root, 1240, 800); scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource("/css/urbansys.css")).toExternalForm());
        stage.setTitle("UrbanSys — Smart Traffic Monitoring Station Resource Manager Simulator"); stage.setMinWidth(900); stage.setMinHeight(650); stage.setScene(scene); stage.show();
    }

    private void show(String page) {
        title.setText(page); content.getChildren().clear();
        switch (page) {
            case "Overview Dashboard" -> dashboard(); case "Memory Management" -> memoryView(); case "Page Replacement" -> pagingView();
            case "File Management" -> fileView(); case "Disk Scheduling" -> diskView(); case "Algorithm Comparison" -> comparison();
            case "System Logs" -> logsView(); case "Settings" -> settings(); default -> about();
        }
    }

    private void dashboard() {
        Allocation m = latestMemory != null ? latestMemory : memory.run(memoryHoles(), memoryProcesses(), "First Fit");
        Paging p = latestPaging != null ? latestPaging : paging.run(pageReferences(), 3, "FIFO"); FileResult f = latestFiles != null ? latestFiles : files.run(48, defaultFileOps(), "contiguous");
        DiskSchedule d = latestDisk != null ? latestDisk : disk.run(200, 90, 1, defaultRequests(), "FCFS");
        BarChart<String,Number> memoryChart=barChart("Memory utilization (%)");XYChart.Series<String,Number> memorySeries=new XYChart.Series<>();
        for(String a:List.of("First Fit","Best Fit","Worst Fit"))memorySeries.getData().add(new XYChart.Data<>(a,memory.run(memoryHoles(),memoryProcesses(),a).utilizationPercent()));memoryChart.getData().add(memorySeries);
        BarChart<String,Number> pageChart=barChart("Page faults · 3 frames");XYChart.Series<String,Number> pageSeries=new XYChart.Series<>();for(String a:List.of("FIFO","LRU","Optimal"))pageSeries.getData().add(new XYChart.Data<>(a,paging.run(pageReferences(),3,a).faults()));pageChart.getData().add(pageSeries);
        PieChart diskBlocks=new PieChart(FXCollections.observableArrayList(new PieChart.Data("Free",f.freeBlocks()),new PieChart.Data("Occupied",f.capacity()-f.freeBlocks())));diskBlocks.setTitle("Simulated file-system blocks");
        BarChart<String,Number> diskChart=barChart("Disk movement · cylinders");XYChart.Series<String,Number> diskSeries=new XYChart.Series<>();for(String a:List.of("FCFS","SSTF","SCAN","C-SCAN","LOOK","C-LOOK"))diskSeries.getData().add(new XYChart.Data<>(a,disk.run(200,90,1,defaultRequests(),a).totalMovement()));diskChart.getData().add(diskSeries);
        VBox recent=new VBox(6);List<SimulationLogService.Event> events=simulationLogs.read();if(events.isEmpty())recent.getChildren().add(new Label("No simulation activity recorded yet."));else events.stream().skip(Math.max(0,events.size()-5)).forEach(event->recent.getChildren().add(new Label(event.timestamp()+" · "+event.module()+" · "+event.description())));
        content.getChildren().addAll(new Label("Simulation status · Ready · live results from original station datasets."),
                new FlowPane(12,12,metric("Memory allocated", m.allocatedMb() + " MB"), metric("Memory waiting", Integer.toString(m.waiting().size())), metric("Memory utilization", String.format("%.1f%%", m.utilizationPercent())), metric("External fragmentation", m.externalFragmentationMb() + " MB"), metric("Page hits / faults", p.hits() + " / " + p.faults()), metric("Page hit ratio", String.format("%.1f%%", 100*p.hitRatio())), metric("Disk blocks free", f.freeBlocks() + " / " + f.capacity()), metric("File ops succeeded", Long.toString(f.outcomes().stream().filter(o->!o.startsWith("Failed")).count())), metric("File ops failed", Long.toString(f.outcomes().stream().filter(o->o.startsWith("Failed")).count())), metric("Disk head travel", d.totalMovement() + " cylinders"), metric("Urgent service position", Integer.toString(d.urgentPosition())), metric("Movement through urgent", d.movementBeforeUrgent() + " cylinders")),
                new FlowPane(12,12,card("Memory",memoryChart),card("Paging",pageChart),card("File-system blocks",diskBlocks),card("Disk scheduling",diskChart)),
                card("Recent simulation activity",recent),new FlowPane(8,8,navButton("Memory management","Memory Management"),navButton("Page replacement","Page Replacement"),navButton("File management","File Management"),navButton("Disk scheduling","Disk Scheduling"),navButton("Compare algorithms","Algorithm Comparison")));
    }

    private void memoryView() {
        TextField holes = field(join(memoryHoles()), "Memory holes in MB, comma separated");
        TextArea processText = new TextArea(processesText(memoryProcesses())); processText.setPrefRowCount(8);
        ComboBox<String> policy = combo("First Fit", "Best Fit", "Worst Fit");
        VBox visualization = new VBox(8); Label status = new Label("Run an allocation to inspect the result.");
        var resultRef = new Allocation[1]; var stepRef = new int[]{-1}; var initialHoles = new int[][]{memoryHoles().stream().mapToInt(Integer::intValue).toArray()}; var timeline = new Timeline[1];
        Runnable render = () -> {
            visualization.getChildren().clear(); Allocation result = resultRef[0]; if (result == null) return;
            int step = stepRef[0]; List<Integer> remaining = step < 0 ? Arrays.stream(initialHoles[0]).boxed().toList() : result.steps().get(step).holesAfter();
            String summary = step < 0 ? "Initial memory layout" : "Step " + (step + 1) + " / " + result.steps().size() + " · " + result.steps().get(step).processName() + " requests " + result.steps().get(step).requestedMb() + " MB · " + (result.steps().get(step).holeIndex() < 0 ? "waiting" : "placed in hole " + (result.steps().get(step).holeIndex() + 1));
            status.setText(summary);
            for (int i = 0; i < remaining.size(); i++) { HBox row = new HBox(10); row.getChildren().addAll(new Label("Hole " + (i + 1)), new ProgressBar(remaining.get(i) / (double)Math.max(1, Arrays.stream(initialHoles[0]).max().orElse(1))), new Label(remaining.get(i) + " MB free")); visualization.getChildren().add(row); }
        };
        Button run = new Button("Run selected algorithm"); run.setOnAction(e -> {
            try { if(timeline[0]!=null)timeline[0].stop();List<Integer> h = parseInts(holes.getText()); List<Process> proc = parseProcesses(processText.getText()); Allocation result = memory.run(h, proc, policy.getValue()); latestMemory=result; initialHoles[0] = h.stream().mapToInt(Integer::intValue).toArray(); resultRef[0] = result; stepRef[0] = result.steps().size()-1; render.run();
                status.setText(String.format("Allocated %d MB · %.1f%% utilization · %d MB external fragmentation · %d waiting", result.allocatedMb(), result.utilizationPercent(), result.externalFragmentationMb(), result.waiting().size()));
                log("Memory", policy.getValue(), status.getText());
            } catch (RuntimeException ex) { error(status, ex); }
        });
        Button compare = new Button("Compare all"); compare.setOnAction(e -> {
            try { List<Integer> h = parseInts(holes.getText()); List<Process> proc = parseProcesses(processText.getText()); VBox rows = new VBox(8);var report=new ArrayList<String[]>();report.add(new String[]{"algorithm","allocated_mb","total_mb","utilization_percent","largest_hole_mb","external_fragmentation_mb","waiting_count"});
                for (String a : List.of("First Fit", "Best Fit", "Worst Fit")) { Allocation r = memory.run(h, proc, a); rows.getChildren().add(card(a, new Label(String.format("Allocated %d MB · utilization %.1f%% · external fragmentation %d MB · waiting %d", r.allocatedMb(), r.utilizationPercent(), r.externalFragmentationMb(), r.waiting().size()))));report.add(new String[]{a,String.valueOf(r.allocatedMb()),String.valueOf(r.totalMb()),String.valueOf(r.utilizationPercent()),String.valueOf(r.largestHoleMb()),String.valueOf(r.externalFragmentationMb()),String.valueOf(r.waiting().size())}); }
                content.getChildren().add(card("Identical-input memory comparison",new VBox(8,rows,comparisonExports(report,"memory-comparison"))));
            } catch (RuntimeException ex) { error(status, ex); }
        });
        Button prev = new Button("Previous step"); prev.setOnAction(e -> { if (resultRef[0] != null && stepRef[0] > -1) { stepRef[0]--; render.run(); } });
        Button next = new Button("Next step"); next.setOnAction(e -> { if (resultRef[0] != null && stepRef[0] + 1 < resultRef[0].steps().size()) { stepRef[0]++; render.run(); } });
        Button reset = new Button("Reset"); reset.setOnAction(e -> { if(timeline[0]!=null)timeline[0].stop();stepRef[0]=-1;if(resultRef[0]!=null)render.run();else{visualization.getChildren().clear();status.setText("Run an allocation to inspect the result.");} });
        Slider speed=new Slider(.25,4,1);speed.setShowTickLabels(true);speed.setMajorTickUnit(1);Button play=new Button("Play");play.setOnAction(e->{if(resultRef[0]==null)return;if(timeline[0]!=null)timeline[0].stop();if(stepRef[0]+1>=resultRef[0].steps().size())stepRef[0]=-1;timeline[0]=new Timeline(new KeyFrame(Duration.seconds(1),event->{if(stepRef[0]+1>=resultRef[0].steps().size()){timeline[0].stop();return;}stepRef[0]++;render.run();}));timeline[0].setCycleCount(Timeline.INDEFINITE);timeline[0].setRate(speed.getValue());timeline[0].play();});speed.valueProperty().addListener((o,a,b)->{if(timeline[0]!=null)timeline[0].setRate(b.doubleValue());});Button pause=new Button("Pause");pause.setOnAction(e->{if(timeline[0]!=null)timeline[0].pause();});Button resume=new Button("Resume");resume.setOnAction(e->{if(timeline[0]!=null)timeline[0].play();});
        Button export = new Button("Export result JSON"); export.setOnAction(e -> { if (resultRef[0] != null) saveJson(resultRef[0], "memory-result.json"); });
        Button csv = new Button("Export metrics CSV"); csv.setOnAction(e -> { if(resultRef[0]!=null)saveCsv(List.of(new String[]{"algorithm","allocated_mb","total_mb","utilization_percent","largest_hole_mb","external_fragmentation_mb","waiting_count"},new String[]{resultRef[0].algorithm(),String.valueOf(resultRef[0].allocatedMb()),String.valueOf(resultRef[0].totalMb()),String.valueOf(resultRef[0].utilizationPercent()),String.valueOf(resultRef[0].largestHoleMb()),String.valueOf(resultRef[0].externalFragmentationMb()),String.valueOf(resultRef[0].waiting().size())}),"memory-results.csv"); });
        Button importData=new Button("Import JSON");importData.setOnAction(e->importJson(node->{var values=new ArrayList<Integer>();node.get("holesMb").forEach(x->values.add(x.asInt()));var ps=new ArrayList<Process>();node.get("processes").forEach(x->ps.add(new Process(x.get("id").asText(),x.get("name").asText(),x.get("memoryMb").asInt())));memory.run(values,ps,policy.getValue());holes.setText(join(values));processText.setText(processesText(ps));},status));
        Button restore=new Button("Restore defaults");restore.setOnAction(e->{holes.setText(join(memoryHoles()));processText.setText(processesText(memoryProcesses()));run.fire();});
        Button exportInput=new Button("Export inputs");exportInput.setOnAction(e->{try{saveJson(Map.of("holesMb",parseInts(holes.getText()),"processes",parseProcesses(processText.getText())),"memory-input.json");}catch(RuntimeException ex){error(status,ex);}});
        content.getChildren().addAll(card("Memory holes", holes), card("Processes · one per line: name,memoryMB", processText), new FlowPane(8,8,policy,run,compare,prev,next,play,pause,resume,reset,new Label("Speed"),speed,importData,restore,exportInput,export,csv), card("Allocation timeline and free-hole view", new VBox(8, status, visualization)));
    }

    private void pagingView() {
        TextField refs = field(join(pageReferences()), "Page reference string"); ComboBox<Integer> frameCount = new ComboBox<>(FXCollections.observableArrayList(3,4,5)); frameCount.setValue(3);
        ComboBox<String> algorithm = combo("FIFO", "LRU", "Optimal"); VBox resultBox = new VBox(8); Label status = new Label("Run an algorithm to show frame transitions.");
        var resultRef = new Paging[1]; var stepRef = new int[]{-1}; var timeline=new Timeline[1];
        Runnable render = () -> { Paging r = resultRef[0]; if (r == null) return; int i = stepRef[0]; if (i < 0) { status.setText("Ready · " + r.frames() + " frames · " + r.references().size() + " references"); resultBox.getChildren().setAll(status); return; }
            List<Integer> state = r.states().get(i); boolean hit = i > 0 && r.states().get(i - 1).contains(r.references().get(i));
            Integer evicted = i > 0 && !hit ? r.states().get(i-1).stream().filter(page -> !state.contains(page)).findFirst().orElse(null) : null;
            int hitsSoFar=(int)java.util.stream.IntStream.rangeClosed(0,i).filter(step->step>0&&r.states().get(step-1).contains(r.references().get(step))).count();int observed=i+1;double hitRatio=100.0*hitsSoFar/observed;
            status.setText("Reference " + (i + 1) + ": page " + r.references().get(i) + (hit ? " · HIT" : " · FAULT" + (evicted==null?"":" · replaced page "+evicted)) + " · " + state + String.format(" · hits %d, faults %d · hit/fault ratio %.1f%% / %.1f%%",hitsSoFar,observed-hitsSoFar,hitRatio,100-hitRatio));
            HBox cells = new HBox(10); for (int j=0;j<r.frames();j++) { Label value=new Label(j<state.size()?"Page "+state.get(j):"Empty");if(j<state.size()&&state.get(j).equals(r.references().get(i))&&!hit)value.setStyle("-fx-text-fill:#7edbd3; -fx-font-weight:bold;");cells.getChildren().add(card("Frame "+(j+1),value)); }
            resultBox.getChildren().setAll(status, cells);
        };
        Button run = new Button("Run selected"); run.setOnAction(e -> { try { if(timeline[0]!=null)timeline[0].stop();Paging r = paging.run(parseInts(refs.getText()), frameCount.getValue(), algorithm.getValue()); latestPaging=r; resultRef[0]=r; stepRef[0]=0; render.run(); log("Paging", algorithm.getValue(), "Frames="+r.frames()+", faults="+r.faults()+", hits="+r.hits()); } catch (RuntimeException ex) { error(status,ex); } });
        Button compare = new Button("Compare 9 combinations"); compare.setOnAction(e -> { try { List<Integer> sequence=parseInts(refs.getText()); VBox rows=new VBox(7);var report=new ArrayList<String[]>();report.add(new String[]{"algorithm","frames","references","hits","faults","hit_ratio","fault_ratio"});for(int frames:List.of(3,4,5))for(String a:List.of("FIFO","LRU","Optimal")){Paging r=paging.run(sequence,frames,a); rows.getChildren().add(new Label(String.format("%-7s · %d frames · faults %d · hits %d · hit ratio %.1f%%",a,frames,r.faults(),r.hits(),100*r.hitRatio())));report.add(new String[]{a,String.valueOf(frames),String.valueOf(sequence.size()),String.valueOf(r.hits()),String.valueOf(r.faults()),String.valueOf(r.hitRatio()),String.valueOf((double)r.faults()/sequence.size())});} boolean anomaly=paging.belady(sequence,"FIFO"); rows.getChildren().add(new Label("FIFO Belady anomaly (3 → 4 frames): "+(anomaly?"detected":"not detected"))); resultBox.getChildren().setAll(rows,comparisonExports(report,"paging-comparison")); } catch(RuntimeException ex){error(status,ex);} });
        Button previous=new Button("Previous"); previous.setOnAction(e->{if(resultRef[0]!=null&&stepRef[0]>0){stepRef[0]--;render.run();}}); Button next=new Button("Next"); next.setOnAction(e->{if(resultRef[0]!=null&&stepRef[0]+1<resultRef[0].references().size()){stepRef[0]++;render.run();}}); Button reset=new Button("Reset"); reset.setOnAction(e->{if(timeline[0]!=null)timeline[0].stop();stepRef[0]=-1;if(resultRef[0]!=null)render.run();else{resultBox.getChildren().clear();status.setText("Run an algorithm to show frame transitions.");}}); Button export=new Button("Export JSON");export.setOnAction(e->{if(resultRef[0]!=null)saveJson(resultRef[0],"paging-result.json");});
        Slider speed=new Slider(.25,4,1);speed.setShowTickLabels(true);speed.setMajorTickUnit(1);Button play=new Button("Play");play.setOnAction(e->{if(resultRef[0]==null)return;if(timeline[0]!=null)timeline[0].stop();if(stepRef[0]+1>=resultRef[0].references().size())stepRef[0]=-1;timeline[0]=new Timeline(new KeyFrame(Duration.seconds(1),event->{if(stepRef[0]+1>=resultRef[0].references().size()){timeline[0].stop();return;}stepRef[0]++;render.run();}));timeline[0].setCycleCount(Timeline.INDEFINITE);timeline[0].setRate(speed.getValue());timeline[0].play();});speed.valueProperty().addListener((o,a,b)->{if(timeline[0]!=null)timeline[0].setRate(b.doubleValue());});Button pause=new Button("Pause");pause.setOnAction(e->{if(timeline[0]!=null)timeline[0].pause();});Button resume=new Button("Resume");resume.setOnAction(e->{if(timeline[0]!=null)timeline[0].play();});
        Button csv=new Button("Export metrics CSV");csv.setOnAction(e->{if(resultRef[0]!=null){Paging r=resultRef[0];saveCsv(List.of(new String[]{"algorithm","frames","references","hits","faults","hit_ratio"},new String[]{r.algorithm(),String.valueOf(r.frames()),String.valueOf(r.references().size()),String.valueOf(r.hits()),String.valueOf(r.faults()),String.valueOf(r.hitRatio())}),"paging-results.csv");}});
        Button importData=new Button("Import JSON");importData.setOnAction(e->importJson(node->{var values=new ArrayList<Integer>();node.get("references").forEach(x->values.add(x.asInt()));paging.run(values,frameCount.getValue(),algorithm.getValue());refs.setText(join(values));},status));Button restore=new Button("Restore defaults");restore.setOnAction(e->{refs.setText(join(pageReferences()));run.fire();});Button exportInput=new Button("Export inputs");exportInput.setOnAction(e->{try{saveJson(Map.of("pageSizeKb",4,"references",parseInts(refs.getText())),"paging-input.json");}catch(RuntimeException ex){error(status,ex);}});
        content.getChildren().addAll(card("Demand paging · 4 KB pages", refs), new FlowPane(8,8,frameCount,algorithm,run,compare,previous,next,play,pause,resume,reset,new Label("Speed"),speed,importData,restore,exportInput,export,csv), card("Frame state and playback", resultBox));
    }

    private void fileView() {
        Spinner<Integer> capacity = new Spinner<>(32, 64, 48);
        ComboBox<String> policy = combo("contiguous", "indexed");
        var resultRef = new FileResult[1]; var stepRef = new int[]{-1}; var timeline = new Timeline[1];
        TextArea ops = new TextArea(fileOpsText(defaultFileOps())); ops.setPrefRowCount(8);
        Label status = new Label("Operation sequence: action,name,size per line."); status.setWrapText(true); status.setMaxWidth(Double.MAX_VALUE);
        FlowPane grid = new FlowPane(6, 6); HBox bits = new HBox(3); TableView<FileEntry> directory = new TableView<>();
        TableColumn<FileEntry,String> name = new TableColumn<>("File"); name.setCellValueFactory(x -> new javafx.beans.property.SimpleStringProperty(x.getValue().name()));
        TableColumn<FileEntry,String> location = new TableColumn<>("Data blocks"); location.setCellValueFactory(x -> new javafx.beans.property.SimpleStringProperty(x.getValue().blocks().toString()));
        TableColumn<FileEntry,String> index = new TableColumn<>("Index block"); index.setCellValueFactory(x -> new javafx.beans.property.SimpleStringProperty(String.valueOf(x.getValue().indexBlock())));
        directory.getColumns().addAll(name, location, index); directory.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        Runnable render = () -> {
            grid.getChildren().clear(); bits.getChildren().clear();
            FileResult result = resultRef[0]; if (result == null) return;
            Map<Integer,String> used; Map<String,FileEntry> entries; List<Boolean> vector; String message;
            if (stepRef[0] < 0) { used = Map.of(); entries = Map.of(); vector = Collections.nCopies(result.capacity(), false); message = "Initial disk · all blocks free."; }
            else { FileStep step = result.steps().get(stepRef[0]); used = step.blocks(); entries = step.directory(); vector = step.bitVector(); message = "Operation " + (stepRef[0] + 1) + " / " + result.steps().size() + " · " + step.message(); }
            for (int blockIndex = 0; blockIndex < result.capacity(); blockIndex++) {
                String owner = used.get(blockIndex); Label block = new Label(String.format("%02d", blockIndex)); block.setMinSize(36, 32);
                block.setStyle(owner == null ? "-fx-background-color:#253448;" : "-fx-background-color:" + (owner.endsWith("[index]") ? "#d9a441;" : "#238a91;") + "-fx-background-radius:5;");
                block.setTooltip(new Tooltip(owner == null ? "Free" : owner)); grid.getChildren().add(block); bits.getChildren().add(new Label(vector.get(blockIndex) ? "1" : "0"));
            }
            directory.setItems(FXCollections.observableArrayList(entries.values()));
            long free = vector.stream().filter(occupied -> !occupied).count(); status.setText(message + " · free blocks: " + free + " / " + result.capacity());
        };
        Button run = new Button("Run file operations"); run.setOnAction(e -> { try {
            if (timeline[0] != null) timeline[0].stop(); List<FileOperation> parsed = parseFileOps(ops.getText());
            resultRef[0] = files.run(capacity.getValue(), parsed, policy.getValue()); latestFiles=resultRef[0]; stepRef[0] = resultRef[0].steps().size() - 1; render.run();
            String simulationId=UUID.randomUUID().toString();
            resultRef[0].steps().forEach(step -> simulationLogs.record(step.succeeded() ? "INFO" : "WARN", "File system", policy.getValue(),
                    step.operation().action(), step.message(), step.succeeded() ? "" : step.message(), simulationId));
            if(resultRef[0].steps().isEmpty())simulationLogs.record("INFO","File system",policy.getValue(),"Run operations","No operations supplied","",simulationId);
        } catch (RuntimeException ex) { error(status, ex); } });
        Button previous = new Button("Previous"); previous.setOnAction(e -> { if (resultRef[0] != null && stepRef[0] > -1) { stepRef[0]--; render.run(); } });
        Button next = new Button("Next"); next.setOnAction(e -> { if (resultRef[0] != null && stepRef[0] + 1 < resultRef[0].steps().size()) { stepRef[0]++; render.run(); } });
        Slider speed = new Slider(.25, 4, 1); speed.setShowTickLabels(true); speed.setMajorTickUnit(1);
        Button play = new Button("Play"); play.setOnAction(e -> { if (resultRef[0] == null) return; if (timeline[0] != null) timeline[0].stop(); if (stepRef[0] + 1 >= resultRef[0].steps().size()) stepRef[0] = -1;
            timeline[0] = new Timeline(new KeyFrame(Duration.seconds(1), event -> { if (stepRef[0] + 1 >= resultRef[0].steps().size()) { timeline[0].stop(); return; } stepRef[0]++; render.run(); })); timeline[0].setCycleCount(Timeline.INDEFINITE); timeline[0].setRate(speed.getValue()); timeline[0].play(); });
        speed.valueProperty().addListener((o, oldValue, value) -> { if (timeline[0] != null) timeline[0].setRate(value.doubleValue()); });
        Button pause = new Button("Pause"); pause.setOnAction(e -> { if (timeline[0] != null) timeline[0].pause(); }); Button resume = new Button("Resume"); resume.setOnAction(e -> { if (timeline[0] != null) timeline[0].play(); });
        Button reset = new Button("Reset"); reset.setOnAction(e -> { if (timeline[0] != null) timeline[0].stop(); stepRef[0] = -1; render.run(); });
        Button export = new Button("Export result JSON"); export.setOnAction(e -> { if (resultRef[0] != null) saveJson(resultRef[0], "file-allocation-result.json"); });
        Button csv = new Button("Export operations CSV"); csv.setOnAction(e -> { if (resultRef[0] != null) { var rows = new ArrayList<String[]>(); rows.add(new String[]{"index","action","name","size","succeeded","message"}); for (FileStep step : resultRef[0].steps()) rows.add(new String[]{String.valueOf(step.operationIndex()),step.operation().action(),step.operation().name(),String.valueOf(step.operation().size()),String.valueOf(step.succeeded()),step.message()}); saveCsv(rows,"file-operations-results.csv"); } });
        Button importData = new Button("Import JSON"); importData.setOnAction(e -> importJson(node -> { int importedCapacity = node.get("capacity").asInt(); List<FileOperation> importedOps = readFileOps(node.get("operations")); files.run(importedCapacity, importedOps, policy.getValue()); capacity.getValueFactory().setValue(importedCapacity); ops.setText(fileOpsText(importedOps)); }, status));
        Button restore = new Button("Restore defaults"); restore.setOnAction(e -> { capacity.getValueFactory().setValue(48); ops.setText(fileOpsText(defaultFileOps())); run.fire(); });
        Button exportInput = new Button("Export inputs"); exportInput.setOnAction(e -> { try { saveJson(Map.of("capacity",capacity.getValue(),"operations",parseFileOps(ops.getText())),"file-operations-input.json"); } catch (RuntimeException ex) { error(status,ex); } });
        content.getChildren().addAll(card("Disk capacity and operations", new VBox(8, new FlowPane(8,8,capacity,policy,run,previous,next,play,pause,resume,reset,new Label("Speed"),speed,importData,restore,exportInput,export,csv),ops,status)),
                card("Disk block grid · gold blocks are indexed file index blocks",grid), card("Directory",directory), card("Free-space bit vector · 1 = occupied",bits)); run.fire();
    }

    private void diskView() {
        Spinner<Integer> size=new Spinner<>(200,1000,200); Spinner<Integer> head=new Spinner<>(0,999,90); size.valueProperty().addListener((o,a,b)->head.getValueFactory().setValue(Math.min(head.getValue(),b-1)));
        ComboBox<String> direction=combo("Up","Down");ComboBox<String> algorithm=combo("FCFS","SSTF","SCAN","C-SCAN","LOOK","C-LOOK");
        TextArea queue=new TextArea(requestsText(defaultRequests()));queue.setPrefRowCount(5);Label status=new Label("One cylinder per line. Add ! to mark an urgent request.");LineChart<Number,Number> chart=new LineChart<>(new NumberAxis(),new NumberAxis());chart.setTitle("Disk head path · x = service/travel step · y = cylinder");chart.setCreateSymbols(true);chart.setLegendVisible(false);var resultRef=new DiskSchedule[1];var stepRef=new int[]{0};var timeline=new Timeline[1];
        Button run=new Button("Run selected");run.setOnAction(e->{try{List<Request> req=parseRequests(queue.getText());DiskSchedule r=disk.run(size.getValue(),head.getValue(),direction.getValue().equals("Up")?1:-1,req,algorithm.getValue());latestDisk=r;resultRef[0]=r;stepRef[0]=0;displayDisk(chart,r,0);status.setText("Movement: "+r.totalMovement()+" cylinders · average/request: "+String.format("%.1f",r.averageMovement())+" · urgent service: "+r.urgentPosition()+" · movement through urgent service: "+r.movementBeforeUrgent());log("Disk",algorithm.getValue(),status.getText());}catch(RuntimeException ex){error(status,ex);}});
        Button compare=new Button("Compare all");compare.setOnAction(e->{try{List<Request> req=parseRequests(queue.getText());VBox rows=new VBox(5);var report=new ArrayList<String[]>();report.add(new String[]{"algorithm","requests","total_movement","average_movement","urgent_position","movement_through_urgent"});for(String a:List.of("FCFS","SSTF","SCAN","C-SCAN","LOOK","C-LOOK")){DiskSchedule r=disk.run(size.getValue(),head.getValue(),direction.getValue().equals("Up")?1:-1,req,a);rows.getChildren().add(new Label(a+" · "+r.totalMovement()+" cylinders · urgent #"+r.urgentPosition()+" · before/through urgent "+r.movementBeforeUrgent()));report.add(new String[]{a,String.valueOf(r.requestCount()),String.valueOf(r.totalMovement()),String.valueOf(r.averageMovement()),String.valueOf(r.urgentPosition()),String.valueOf(r.movementBeforeUrgent())});}content.getChildren().add(card("Equivalent queue comparison",new VBox(8,rows,comparisonExports(report,"disk-comparison"))));}catch(RuntimeException ex){error(status,ex);}});
        Button previous=new Button("Previous");previous.setOnAction(e->{if(resultRef[0]!=null&&stepRef[0]>0){stepRef[0]--;displayDisk(chart,resultRef[0],stepRef[0]);}});Button next=new Button("Next");next.setOnAction(e->{if(resultRef[0]!=null&&stepRef[0]+1<resultRef[0].order().size()){stepRef[0]++;displayDisk(chart,resultRef[0],stepRef[0]);}});Slider speed=new Slider(.25,4,1);speed.setShowTickLabels(true);speed.setMajorTickUnit(1);Button play=new Button("Play");play.setOnAction(e->{if(resultRef[0]==null)return;if(timeline[0]!=null)timeline[0].stop();if(stepRef[0]+1>=resultRef[0].order().size())stepRef[0]=0;timeline[0]=new Timeline(new KeyFrame(Duration.seconds(1),event->{if(stepRef[0]+1>=resultRef[0].order().size()){timeline[0].stop();return;}stepRef[0]++;displayDisk(chart,resultRef[0],stepRef[0]);}));timeline[0].setCycleCount(Timeline.INDEFINITE);timeline[0].setRate(speed.getValue());timeline[0].play();});speed.valueProperty().addListener((o,a,b)->{if(timeline[0]!=null)timeline[0].setRate(b.doubleValue());});Button pause=new Button("Pause");pause.setOnAction(e->{if(timeline[0]!=null)timeline[0].pause();});Button resume=new Button("Resume");resume.setOnAction(e->{if(timeline[0]!=null)timeline[0].play();});Button reset=new Button("Reset");reset.setOnAction(e->{if(timeline[0]!=null)timeline[0].stop();stepRef[0]=0;if(resultRef[0]!=null)displayDisk(chart,resultRef[0],0);else chart.getData().clear();});
        Button export=new Button("Export JSON");export.setOnAction(e->{if(resultRef[0]!=null)saveJson(resultRef[0],"disk-schedule-result.json");});Button csv=new Button("Export metrics CSV");csv.setOnAction(e->{if(resultRef[0]!=null){DiskSchedule r=resultRef[0];saveCsv(List.of(new String[]{"algorithm","request_count","total_movement","average_per_request","urgent_position","movement_through_urgent"},new String[]{r.algorithm(),String.valueOf(r.requestCount()),String.valueOf(r.totalMovement()),String.valueOf(r.averageMovement()),String.valueOf(r.urgentPosition()),String.valueOf(r.movementBeforeUrgent())}),"disk-schedule-results.csv");}});
        Button importData=new Button("Import JSON");importData.setOnAction(e->importJson(node->{int importedSize=node.get("size").asInt(),importedHead=node.get("head").asInt();String importedDirection=node.get("direction").asText().equalsIgnoreCase("up")?"Up":"Down";int urgent=node.get("urgentRequestIndex").asInt(-1);var imported=new ArrayList<Request>();for(int i=0;i<node.get("requests").size();i++)imported.add(new Request(node.get("requests").get(i).asInt(),i==urgent));disk.run(importedSize,importedHead,importedDirection.equals("Up")?1:-1,imported,algorithm.getValue());size.getValueFactory().setValue(importedSize);head.getValueFactory().setValue(importedHead);direction.setValue(importedDirection);queue.setText(requestsText(imported));},status));Button restore=new Button("Restore defaults");restore.setOnAction(e->{size.getValueFactory().setValue(200);head.getValueFactory().setValue(90);direction.setValue("Up");queue.setText(requestsText(defaultRequests()));run.fire();});Button exportInput=new Button("Export inputs");exportInput.setOnAction(e->{try{List<Request> r=parseRequests(queue.getText());saveJson(Map.of("size",size.getValue(),"head",head.getValue(),"direction",direction.getValue().toLowerCase(Locale.ROOT),"urgentRequestIndex",r.stream().anyMatch(Request::urgent)?java.util.stream.IntStream.range(0,r.size()).filter(i->r.get(i).urgent()).findFirst().orElse(-1):-1,"requests",r.stream().map(Request::cylinder).toList()),"disk-requests-input.json");}catch(RuntimeException ex){error(status,ex);}});
        content.getChildren().addAll(card("Disk configuration",new VBox(8,new FlowPane(8,8,size,head,direction,algorithm,run,compare,previous,next,play,pause,resume,reset,new Label("Speed"),speed,importData,restore,exportInput,export,csv),queue,status)),card("Head movement path",chart));run.fire();
    }

    private void comparison() {
        var holes=memoryHoles();var processes=memoryProcesses();var refs=pageReferences();var requests=defaultRequests();var report=new ArrayList<String[]>();
        report.add(new String[]{"module","algorithm","configuration","allocated_or_hits","faults_or_waiting","utilization_or_ratio","fragmentation_or_movement","urgent_position"});
        VBox rows=new VBox(8);BarChart<String,Number> memoryChart=barChart("External fragmentation (MB)");XYChart.Series<String,Number> memorySeries=new XYChart.Series<>();
        for(String a:List.of("First Fit","Best Fit","Worst Fit")){Allocation r=memory.run(holes,processes,a);rows.getChildren().add(card(a,new Label("Utilization "+String.format("%.1f%%",r.utilizationPercent())+" · external fragmentation "+r.externalFragmentationMb()+" MB · waiting "+r.waiting().size())));memorySeries.getData().add(new XYChart.Data<>(a,r.externalFragmentationMb()));report.add(new String[]{"memory",a,"default",String.valueOf(r.allocatedMb()),String.valueOf(r.waiting().size()),String.valueOf(r.utilizationPercent()),String.valueOf(r.externalFragmentationMb()),""});}
        memoryChart.getData().add(memorySeries);
        BarChart<String,Number> pageChart=barChart("Page faults by frame count");for(String a:List.of("FIFO","LRU","Optimal")){XYChart.Series<String,Number> series=new XYChart.Series<>();series.setName(a);for(int frames:List.of(3,4,5)){Paging r=paging.run(refs,frames,a);series.getData().add(new XYChart.Data<>(String.valueOf(frames),r.faults()));rows.getChildren().add(new Label(a+" · "+frames+" frames · faults "+r.faults()+" · hits "+r.hits()));report.add(new String[]{"paging",a,frames+" frames",String.valueOf(r.hits()),String.valueOf(r.faults()),String.valueOf(r.hitRatio()),"", ""});}pageChart.getData().add(series);}
        int min=Integer.MAX_VALUE;String diskWinner="";BarChart<String,Number> diskChart=barChart("Total head movement (cylinders)");XYChart.Series<String,Number> diskSeries=new XYChart.Series<>();for(String a:List.of("FCFS","SSTF","SCAN","C-SCAN","LOOK","C-LOOK")){DiskSchedule r=disk.run(200,90,1,requests,a);rows.getChildren().add(new Label(a+" · total movement "+r.totalMovement()+" · urgent request #"+r.urgentPosition()));diskSeries.getData().add(new XYChart.Data<>(a,r.totalMovement()));report.add(new String[]{"disk",a,"default",String.valueOf(r.requestCount()),"",String.valueOf(r.averageMovement()),String.valueOf(r.totalMovement()),String.valueOf(r.urgentPosition())});if(r.totalMovement()<min){min=r.totalMovement();diskWinner=a;}}diskChart.getData().add(diskSeries);
        rows.getChildren().add(new Label("Lowest movement on this queue: "+diskWinner+". Urgent response and travel efficiency are reported separately."));
        FileResult contiguous=files.run(48,defaultFileOps(),"contiguous"),indexed=files.run(48,defaultFileOps(),"indexed");rows.getChildren().add(new Label("File allocation on identical operations · contiguous free "+contiguous.freeBlocks()+" · indexed free "+indexed.freeBlocks()+" · indexed overhead includes one index block per file."));
        report.add(new String[]{"files","contiguous","48 blocks",String.valueOf(contiguous.directory().size()),String.valueOf(contiguous.outcomes().stream().filter(o->o.startsWith("Failed")).count()),"",String.valueOf(contiguous.freeBlocks()),""});
        report.add(new String[]{"files","indexed","48 blocks",String.valueOf(indexed.directory().size()),String.valueOf(indexed.outcomes().stream().filter(o->o.startsWith("Failed")).count()),"",String.valueOf(indexed.freeBlocks()),""});
        Button exportCsv=new Button("Export comparison CSV");exportCsv.setOnAction(e->saveCsv(report,"urbansys-comparison.csv"));Button exportJson=new Button("Export comparison JSON");exportJson.setOnAction(e->saveJson(report.stream().skip(1).map(row->Map.of("module",row[0],"algorithm",row[1],"configuration",row[2],"primaryValue",row[3],"secondaryValue",row[4],"ratio",row[5],"movementOrFragmentation",row[6],"urgentPosition",row[7])).toList(),"urbansys-comparison.json"));
        content.getChildren().addAll(card("Dataset-specific algorithm results",new VBox(8,rows,new FlowPane(8,8,exportCsv,exportJson))),card("Memory fragmentation comparison",memoryChart),card("Paging faults comparison",pageChart),card("Disk movement comparison",diskChart));
    }

    private void logsView() {
        TextField search=field("","Filter by module, algorithm or text");ComboBox<String> severity=combo("All","INFO","WARN","ERROR");TableView<SimulationLogService.Event> table=new TableView<>();
        TableColumn<SimulationLogService.Event,String> timestamp=new TableColumn<>("Timestamp");timestamp.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(x.getValue().timestamp()));
        TableColumn<SimulationLogService.Event,String> level=new TableColumn<>("Severity");level.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(x.getValue().level()));
        TableColumn<SimulationLogService.Event,String> module=new TableColumn<>("Module");module.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(x.getValue().module()));
        TableColumn<SimulationLogService.Event,String> algorithm=new TableColumn<>("Algorithm");algorithm.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(x.getValue().algorithm()));
        TableColumn<SimulationLogService.Event,String> operation=new TableColumn<>("Operation");operation.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(Objects.toString(x.getValue().operation(),"")));
        TableColumn<SimulationLogService.Event,String> summary=new TableColumn<>("Result");summary.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(x.getValue().description()));
        TableColumn<SimulationLogService.Event,String> failure=new TableColumn<>("Failure reason");failure.setCellValueFactory(x->new javafx.beans.property.SimpleStringProperty(Objects.toString(x.getValue().failureReason(),"")));table.getColumns().addAll(timestamp,level,module,algorithm,operation,summary,failure);table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        java.util.function.Supplier<List<SimulationLogService.Event>> filtered=()->simulationLogs.read().stream().filter(event->severity.getValue().equals("All")||event.level().equalsIgnoreCase(severity.getValue())).filter(event->event.toString().toLowerCase(Locale.ROOT).contains(search.getText().toLowerCase(Locale.ROOT))).toList();
        Runnable refresh=()->table.setItems(FXCollections.observableArrayList(filtered.get()));search.textProperty().addListener((o,a,b)->refresh.run());severity.valueProperty().addListener((o,a,b)->refresh.run());
        Button clear=new Button("Clear");clear.setOnAction(e->{simulationLogs.clear();refresh.run();});Button export=new Button("Export filtered TXT");export.setOnAction(e->saveText(String.join(System.lineSeparator(),filtered.get().stream().map(Object::toString).toList()),"urbansys-logs.txt"));Button csv=new Button("Export filtered CSV");csv.setOnAction(e->{var rows=new ArrayList<String[]>();rows.add(new String[]{"timestamp","simulation_id","module","algorithm","operation","severity","result","failure_reason"});filtered.get().forEach(event->rows.add(new String[]{event.timestamp(),event.simulationId(),event.module(),event.algorithm(),Objects.toString(event.operation(),""),event.level(),event.description(),Objects.toString(event.failureReason(),"")}));saveCsv(rows,"urbansys-logs.csv");});refresh.run();content.getChildren().addAll(new FlowPane(10,10,search,severity,clear,export,csv),card("Local simulation log",table));
    }

    private void settings() {
        Label status=new Label("Datasets are original JSON resources. Import validates JSON syntax; dataset editing is available directly in the module text fields.");
        Button importButton=new Button("Import JSON file");importButton.setOnAction(e->{FileChooser chooser=new FileChooser();chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON files","*.json"));File file=chooser.showOpenDialog(stage);if(file!=null)try{json.readTree(file);status.setText("Valid JSON loaded: "+file.getName()+". Copy its values into a module input to run it.");}catch(Exception ex){error(status,ex);}});
        Button exportButton=new Button("Export default datasets");exportButton.setOnAction(e->{try{FileChooser chooser=new FileChooser();chooser.setInitialFileName("urbansys-default-datasets.json");File file=chooser.showSaveDialog(stage);if(file!=null)Files.writeString(file.toPath(),json.writerWithDefaultPrettyPrinter().writeValueAsString(Map.of("memory",Map.of("holesMb",memoryHoles(),"processes",memoryProcesses()),"pageReferences",pageReferences(),"fileOperations",defaultFileOps(),"diskRequests",defaultRequests())));}catch(Exception ex){error(status,ex);}});
        content.getChildren().addAll(card("Dataset management",new VBox(10,importButton,exportButton,status)),card("Simulation scope",new Label("Every displayed quantity is simulated. UrbanSys does not inspect or modify host RAM, filesystems, disks, or kernel state.")));
    }
    private void about(){content.getChildren().add(card("About UrbanSys",new Label("Smart Traffic Monitoring Station Resource Manager Simulator\nJava 21 · JavaFX 21 · Maven\nOffline educational simulator; host resources are not modified.")));}

    private void displayDisk(LineChart<Number,Number> chart,DiskSchedule result,int lastIndex){XYChart.Series<Number,Number> series=new XYChart.Series<>();for(int i=0;i<=Math.min(lastIndex,result.order().size()-1);i++)series.getData().add(new XYChart.Data<>(i,result.order().get(i)));chart.getData().setAll(series);if(result.urgentPathIndex()>=0&&result.urgentPathIndex()<=lastIndex){XYChart.Series<Number,Number> urgent=new XYChart.Series<>();var point=new XYChart.Data<Number,Number>(result.urgentPathIndex(),result.order().get(result.urgentPathIndex()));point.setNode(new Circle(7,Color.web("#ff725e")));urgent.getData().add(point);chart.getData().add(urgent);}}
    private void saveJson(Object value,String name){try{FileChooser chooser=new FileChooser();chooser.setInitialFileName(name);chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON","*.json"));File file=chooser.showSaveDialog(stage);if(file!=null)json.writerWithDefaultPrettyPrinter().writeValue(file,value);}catch(Exception e){new Alert(Alert.AlertType.ERROR,e.getMessage()).showAndWait();}}
    private void importJson(Consumer<com.fasterxml.jackson.databind.JsonNode> load,Label status){try{FileChooser chooser=new FileChooser();chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("JSON","*.json"));File file=chooser.showOpenDialog(stage);if(file!=null){load.accept(json.readTree(file));status.setText("Loaded and validated input JSON: "+file.getName());}}catch(Exception e){error(status,new IllegalArgumentException("Invalid dataset JSON: "+e.getMessage()));}}
    private void saveText(String value,String name){try{FileChooser chooser=new FileChooser();chooser.setInitialFileName(name);File file=chooser.showSaveDialog(stage);if(file!=null)Files.writeString(file.toPath(),value);}catch(Exception e){new Alert(Alert.AlertType.ERROR,e.getMessage()).showAndWait();}}
    private void saveCsv(List<String[]> rows,String name){String text=String.join(System.lineSeparator(),rows.stream().map(row->String.join(",",Arrays.stream(row).map(UrbanSysApplication::csvCell).toList())).toList());saveText(text,name);}
    private FlowPane comparisonExports(List<String[]> rows,String name){Button csv=new Button("Export CSV");csv.setOnAction(e->saveCsv(rows,name+".csv"));Button jsonButton=new Button("Export JSON");jsonButton.setOnAction(e->{String[] header=rows.getFirst();var records=new ArrayList<Map<String,String>>();for(String[] row:rows.stream().skip(1).toList()){var record=new LinkedHashMap<String,String>();for(int i=0;i<header.length;i++)record.put(header[i],row[i]);records.add(record);}saveJson(records,name+".json");});return new FlowPane(8,8,csv,jsonButton);}
    private static String csvCell(String value){return "\""+value.replace("\"","\"\"")+"\"";}
    private void log(String module,String algorithm,String message){simulationLogs.record("INFO",module,algorithm,"Run simulation",message,"",UUID.randomUUID().toString());}
    private void error(Label label,Exception error){String reason=Objects.toString(error.getMessage(),error.getClass().getSimpleName());label.setText("Input error: "+reason);label.setStyle("-fx-text-fill:#ff8d8d;");simulationLogs.record("ERROR","Application","Validation","Validate input","Rejected",reason,UUID.randomUUID().toString());}
    private VBox card(String heading,Node body){VBox box=new VBox(10);box.getStyleClass().add("card");Label label=new Label(heading);label.getStyleClass().add("card-title");box.getChildren().addAll(label,body);return box;}
    private BarChart<String,Number> barChart(String heading){CategoryAxis x=new CategoryAxis();NumberAxis y=new NumberAxis();BarChart<String,Number> chart=new BarChart<>(x,y);chart.setTitle(heading);chart.setAnimated(false);return chart;}
    private HBox metric(String key,String value){return new HBox(8,new Label(key),new Label(value));}
    private Button navButton(String text,String route){Button button=new Button(text);button.setOnAction(e->show(route));return button;}
    private TextField field(String value,String prompt){TextField field=new TextField(value);field.setPromptText(prompt);return field;}
    private ComboBox<String> combo(String... values){ComboBox<String> box=new ComboBox<>(FXCollections.observableArrayList(values));box.setValue(values[0]);return box;}
    private static String join(List<Integer> values){return String.join(",",values.stream().map(String::valueOf).toList());}
    private static List<Integer> parseInts(String source){var result=new ArrayList<Integer>();for(String token:source.trim().split("[,\\s]+"))if(!token.isBlank())result.add(Integer.parseInt(token));if(result.isEmpty())throw new IllegalArgumentException("Enter at least one value");return result;}
    private static List<Process> parseProcesses(String text){var result=new ArrayList<Process>();int id=1;for(String line:text.lines().map(String::trim).filter(s->!s.isBlank()).toList()){String[] pair=line.split(",");if(pair.length!=2)throw new IllegalArgumentException("Use name,memoryMB for each process");result.add(new Process("P"+id++,pair[0].trim(),Integer.parseInt(pair[1].trim())));}if(result.isEmpty())throw new IllegalArgumentException("Enter at least one process");return result;}
    private static String processesText(List<Process> processes){return String.join("\n",processes.stream().map(p->p.name()+","+p.memoryMb()).toList());}
    private static String fileOpsText(List<FileOperation> ops){return String.join("\n",ops.stream().map(o->o.action()+","+o.name()+","+o.size()).toList());}
    private static List<FileOperation> parseFileOps(String text){var out=new ArrayList<FileOperation>();for(String line:text.lines().map(String::trim).filter(s->!s.isBlank()).toList()){String[] p=line.split(",");if(p.length!=3)throw new IllegalArgumentException("Use action,name,size for file operations");out.add(new FileOperation(p[0].trim(),p[1].trim(),Integer.parseInt(p[2].trim())));}return out;}
    private static List<FileOperation> readFileOps(com.fasterxml.jackson.databind.JsonNode node){var out=new ArrayList<FileOperation>();node.forEach(x->out.add(new FileOperation(x.get("action").asText(),x.get("name").asText(),x.get("size").asInt())));return out;}
    private static List<Request> parseRequests(String text){var out=new ArrayList<Request>();for(String line:text.lines().map(String::trim).filter(s->!s.isBlank()).toList()){boolean urgent=line.endsWith("!");out.add(new Request(Integer.parseInt(urgent?line.substring(0,line.length()-1):line),urgent));}if(out.isEmpty())throw new IllegalArgumentException("Enter at least one disk request");return out;}
    private static String requestsText(List<Request> req){return String.join("\n",req.stream().map(r->r.cylinder()+(r.urgent()?"!":"")).toList());}
    private static com.fasterxml.jackson.databind.JsonNode dataset(String file){try(var input=UrbanSysApplication.class.getResourceAsStream("/datasets/"+file)){if(input==null)throw new IllegalStateException("Missing dataset: "+file);return new ObjectMapper().readTree(input);}catch(Exception e){throw new IllegalStateException("Unable to read dataset "+file,e);}}
    private static List<Integer> memoryHoles(){var out=new ArrayList<Integer>();dataset("memory.json").get("holesMb").forEach(x->out.add(x.asInt()));return List.copyOf(out);}
    private static List<Process> memoryProcesses(){var out=new ArrayList<Process>();dataset("memory.json").get("processes").forEach(x->out.add(new Process(x.get("id").asText(),x.get("name").asText(),x.get("memoryMb").asInt())));return List.copyOf(out);}
    private static List<Integer> pageReferences(){var out=new ArrayList<Integer>();dataset("paging.json").get("references").forEach(x->out.add(x.asInt()));return List.copyOf(out);}
    private static List<FileOperation> defaultFileOps(){var out=new ArrayList<FileOperation>();dataset("files.json").get("operations").forEach(x->out.add(new FileOperation(x.get("action").asText(),x.get("name").asText(),x.get("size").asInt())));return List.copyOf(out);}
    private static List<Request> defaultRequests(){var node=dataset("disk.json");int urgent=node.get("urgentRequestIndex").asInt();var out=new ArrayList<Request>();for(int i=0;i<node.get("requests").size();i++)out.add(new Request(node.get("requests").get(i).asInt(),i==urgent));return List.copyOf(out);}
    public static void main(String[] args){launch(args);}
}
