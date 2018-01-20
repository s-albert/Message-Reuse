import { Component, OnInit, ViewChild } from "@angular/core";
import { Message } from "../services/message";
import { MessagesService } from "../services/messages.service";
import { ObservableArray } from "tns-core-modules/data/observable-array/observable-array";
import { Observable } from "tns-core-modules/data/observable/observable";
import { ListViewEventData, RadListView } from "nativescript-pro-ui/listview";
import { RadListViewComponent } from "nativescript-pro-ui/listview/angular";
import { View } from "tns-core-modules/ui/core/view";
import * as SocialShare from "nativescript-social-share";
import { layout } from "tns-core-modules/utils/utils";
import { Router } from "@angular/router";
import { alert, AlertOptions, confirm, ConfirmOptions, prompt, PromptOptions, PromptResult, inputType } from "tns-core-modules/ui/dialogs";
import * as  AppVersion from "nativescript-appversion";
import { Ratings } from "nativescript-ratings";
import * as email from "nativescript-email";
import * as moment from "moment";
// Find the following line in package.json of moment:
// "main": "./moment.js", and change it is follows "main": "moment.js",
// Then moment().locale() can be set properly

import * as platformModule from "tns-core-modules/platform";

@Component({
    selector: "messages-listview",
    moduleId: module.id,
    templateUrl: "./messages.component.html",
    styleUrls: ["./messages.component.css"]
})
export class MessagesComponent implements OnInit {
    [x: string]: any;
    @ViewChild("myListView") listViewComponent: RadListViewComponent;
    private animationApplied = false;
    private leftItem: View;
    private rightItem: View;
    private mainView: View;
    items: Message[];

    private ratings = new Ratings({
        // id: "appname-1.0.0",
        // showOnCount: 5,
        title: "Please rate",
        text: "Will you please rate my app?",
        // agreeButtonText: "Rate Now",
        // remindButtonText: "Remind Me Later",
        // declineButtonText: "No Thanks",
        // androidPackageId: "com.nativescript.demo"
        // iTunesAppId: "12345"
    });

    // This pattern makes use of Angular’s dependency injection implementation to inject an instance of the ItemService service into this class. 
    // Angular knows about this service because it is included in your app’s main NgModule, defined in app.module.ts.
    constructor(
        private messagesService: MessagesService,
        private router: Router) {
        // throw new Error("Hurra");
    }

    ngOnInit(): void {
        this.items = this.messagesService.getMessages();
        this.ratings.init();
        this.ratings.prompt();
    }

    get dataItems(): Message[] {
        return this.items;
    }

    public onItemReordered(args: ListViewEventData) {
        console.log("Item reordered. Old index: " + args.index + " " + "new index: " + args.data.targetIndex);
        this.items = this.messagesService.exchangeMessages(args.index, args.data.targetIndex);
    }

    // >> angular-listview-swipe-action-multiple
    public onCellSwiping(args: ListViewEventData) {
        var swipeLimits = args.data.swipeLimits;
        var swipeView = args['swipeView'];
        this.mainView = args['mainView'];
        this.leftItem = swipeView.getViewById('left-stack');
        this.rightItem = swipeView.getViewById('right-stack');

        if (args.data.x > 0) {
            var leftDimensions = View.measureChild(
                <View>this.leftItem.parent,
                this.leftItem,
                layout.makeMeasureSpec(Math.abs(args.data.x), layout.EXACTLY),
                layout.makeMeasureSpec(this.mainView.getMeasuredHeight(), layout.EXACTLY));
            View.layoutChild(<View>this.leftItem.parent, this.leftItem, 0, 0, leftDimensions.measuredWidth, leftDimensions.measuredHeight);
            this.hideOtherSwipeTemplateView("left");
        } else {
            var rightDimensions = View.measureChild(
                <View>this.rightItem.parent,
                this.rightItem,
                layout.makeMeasureSpec(Math.abs(args.data.x), layout.EXACTLY),
                layout.makeMeasureSpec(this.mainView.getMeasuredHeight(), layout.EXACTLY));

            View.layoutChild(<View>this.rightItem.parent, this.rightItem, this.mainView.getMeasuredWidth() - rightDimensions.measuredWidth, 0, this.mainView.getMeasuredWidth(), rightDimensions.measuredHeight);
            this.hideOtherSwipeTemplateView("right");
        }
    }

    private hideOtherSwipeTemplateView(currentSwipeView: string) {
        switch (currentSwipeView) {
            case "left":
                if (this.rightItem.getActualSize().width != 0) {
                    View.layoutChild(<View>this.rightItem.parent, this.rightItem, this.mainView.getMeasuredWidth(), 0, this.mainView.getMeasuredWidth(), 0);
                }
                break;
            case "right":
                if (this.leftItem.getActualSize().width != 0) {
                    View.layoutChild(<View>this.leftItem.parent, this.leftItem, 0, 0, 0, 0);
                }
                break;
            default:
                break;
        }
    }
    // << angular-listview-swipe-action-multiple

    // >> angular-listview-swipe-action-multiple-limits
    public onSwipeCellStarted(args: ListViewEventData) {
        var swipeLimits = args.data.swipeLimits;
        const width = args['mainView'].getMeasuredWidth();
        swipeLimits.threshold = width * 0.3; // 20% of whole width
        swipeLimits.left = width * 0.6;
        swipeLimits.right = width * 0.3;
    }
    // << angular-listview-swipe-action-multiple-limits

    public onSwipeCellFinished(args: ListViewEventData) {
        if (args.data.x > 200) {
            console.log("Perform left action");
        } else if (args.data.x < -200) {
            console.log("Perform right action");
        }
        this.animationApplied = false;
    }

    public onLeftSwipeClick(args: ListViewEventData) {
        let index = this.listViewComponent.listView.items.indexOf(args.object.bindingContext);
        console.log("Button clicked: " + args.object.id + " for item with index: " + index);
        if (args.object.id == "btnDelete") {
            let options: ConfirmOptions = {
                title: "Delete",
                message: "Are you sure you want to delete the message " + this.items[index].title + "?",
                okButtonText: "Yes",
                cancelButtonText: "No"
            };

            confirm(options).then((result: boolean) => {
                if (result) {
                    this.messagesService.deleteMessage(index);
                }
            });
        }
        else
            this.router.navigate(['/item', index]);
        this.listViewComponent.listView.notifySwipeToExecuteFinished();
    }

    public onRightSwipeClick(args) {
        let index = this.listViewComponent.listView.items.indexOf(args.object.bindingContext);
        console.log("Button clicked: " + args.object.id + " for item with index: " + index);

        let message = this.items[index];

        let text = this.convertText(message.text);

        if (text.startsWith("http")) {
            SocialShare.shareUrl(text, message.title, "How would you like to share the url of " + message.title + "?");
        } else {
            SocialShare.shareText(text, "How would you like to share " + message.title + "?");
        }

        this.listViewComponent.listView.notifySwipeToExecuteFinished();
    }

    private convertText(text: string): string {
        let m = moment().locale(platformModule.device.language);
        console.log("moment locale: " + m.locale());
        let text1 = text.replace("#DATE", m.format("ll"));
        let text2 = text1.replace("#TIME", m.format("LT"));

        return text2;
    }

    public onAdd(args) {
        console.log("Add item tapped.");
        this.router.navigate(['/item', 'new']);
    }

    public onFeedback(args) {
        console.log("Feedback item tapped.");
        email.available()
            .then((available: boolean) => {
                console.log("Email available? " + available);
                if (available) {
                    AppVersion.getVersionName().then((version: string) => {
                        let p: PromptOptions = {
                            title: "Feedback",
                            // message: "Your message:",
                            okButtonText: "OK",
                            cancelButtonText: "Cancel",
                            // neutralButtonText: "Neutral text",
                            // defaultText: "",
                            // inputType: inputType.text
                        }

                        prompt("I appreciate your feedback:").then((result: PromptResult) => {
                            if (result.result) {
                                {
                                    email.compose({
                                        subject: "Message reuse " + version,
                                        body: result.text,
                                        to: ['app.feedback@live.at']
                                    }).then(
                                        function () {
                                            console.log("Email composer closed");
                                        }, function (err) {
                                            console.log("Error: " + err);
                                        }).catch((error) => { alert("Error: " + error) });

                                }
                            }
                        })
                    })
                } else {
                    alert("Email not available");
                }
            })
    }

    public isReorder: boolean = false;

    public onReorder(args) {
        console.log("Reorder item tapped.");
        this.isReorder = !this.isReorder;
    }

    public onInfo(args) {
        console.log("Info item tapped.");
        AppVersion.getVersionName().then((v: string) => {
            console.log("Your app's version is: " + v);
            let options: AlertOptions = {
                title: "Info",
                message: "Message reuse " + v + " by S.Albert",
                okButtonText: "OK"
            };

            alert(options);
        });
    }
}