import { Component, OnInit, ViewChild, ElementRef, AfterViewInit } from "@angular/core";
import { ActivatedRoute } from "@angular/router";
import { Message } from "../services/message";
import { MessagesService } from "../services/messages.service";
import { RouterExtensions } from "nativescript-angular/router";
import { confirm, ConfirmOptions, alert, AlertOptions } from "tns-core-modules/ui/dialogs";
import { AdmobService } from "../services/admob.service";

@Component({
    selector: "ns-details",
    moduleId: module.id,
    templateUrl: "./message-detail.component.html",
    styleUrls: ["./message-detail.component.css"]
})
export class MessageDetailComponent implements OnInit, AfterViewInit {
    
    ngAfterViewInit(): void {
        console.log("ngAfterViewInit");
        this.admobService.createInterstitial();
    }

    item: Message;
    index: number = -1;
    itemBackup = new Message();

    constructor(
        private messageService: MessagesService,
        private admobService: AdmobService,
        private route: ActivatedRoute,
        private routerExtensions: RouterExtensions
    ) {
    }

    ngOnInit(): void {
        const param = this.route.snapshot.params["id"];
        console.log("Parameter: " + param);
        if (param == 'new') {
            this.item = new Message();
        }
        else {
            this.index = +param;
            this.item = this.messageService.getMessage(this.index);
            console.log("title: " + this.item.title + " / text: " + this.item.text);
        }

        this.backup();
    }

    private backup():void {
        this.itemBackup.title = this.item.title;
        this.itemBackup.text = this.item.text;
    }

    public save() {

        if (this.item.text.length > 0) {
            if (this.index == -1)
                this.messageService.addMessage(this.item);
            else
                this.messageService.saveMessages();

            this.backup();
        } else {
            let options = {
                title: "Save",
                message: "The message text must not be empty.",
                okButtonText: "OK"
            };

            alert(options).then(() => {
                console.log("Validation failed.");
            });
        }
    }

    private isDirty(): boolean {
        return this.item.title != this.itemBackup.title || this.item.text != this.itemBackup.text;
    }

    public undo() {
        this.item.title = this.itemBackup.title;
        this.item.text = this.itemBackup.text;
    }

    public goBack() {
        let options = {
            title: "Cancel",
            message: "Are you sure you want to discard the changes?",
            okButtonText: "Yes",
            cancelButtonText: "No"
        };

        if (this.isDirty()) {
            confirm(options).then((result: boolean) => {
                if (result) {
                    this.undo();
                    this.routerExtensions.backToPreviousPage();
                }
            });
        }
        else
            this.routerExtensions.backToPreviousPage();
    }
}