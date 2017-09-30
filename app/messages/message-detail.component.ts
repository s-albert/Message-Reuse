import { Component, OnInit } from "@angular/core";
import { ActivatedRoute } from "@angular/router";

import { Message } from "./message";
import { MessagesService } from "./messages.service";

@Component({
    selector: "ns-details",
    moduleId: module.id,
    templateUrl: "./message-detail.component.html",
})
export class MessageDetailComponent implements OnInit {
    item: Message;

    constructor(
        private itemService: MessagesService,
        private route: ActivatedRoute
    ) { }

    ngOnInit(): void {
        const param = this.route.snapshot.params["id"];
        if (param == 'new') {

        }
        else {
            const id = +param;
            this.item = this.itemService.getMessage(id);
        }
    }
}