package com.cbchp.golden.merge;

import com.cbchp.golden.security.CallerContext;
import com.cbchp.golden.security.CurrentCaller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Admin-only merge management. The path carries only an opaque merge ID. */
@RestController
@RequestMapping("/v1/merges")
public class MergeController {

    private final MergeService mergeService;

    public MergeController(MergeService mergeService) {
        this.mergeService = mergeService;
    }

    @PostMapping("/{mergeId}/undo")
    public MergeService.UndoResult undo(@PathVariable String mergeId) {
        CallerContext caller = CurrentCaller.get();
        return mergeService.undo(caller.tenantId(), mergeId, "admin:" + caller.tenantId());
    }
}
