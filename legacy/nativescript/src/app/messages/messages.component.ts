import { Component, OnInit, ViewChild } from "@angular/core";
import { Message } from "../services/message";
import { MessagesService } from "../services/messages.service";
import {
  ListViewEventData,
  ListViewGridLayout,
  SwipeActionsEventData,
} from "nativescript-ui-listview";
import { RadListViewComponent } from "nativescript-ui-listview/angular";
import {
  View,
  Dialogs,
  ConfirmOptions,
  AlertOptions,
  PromptResult,
  PromptOptions,
} from "@nativescript/core";
import * as SocialShare from "@nativescript/social-share";
import { layout } from "@nativescript/core/utils";
import * as AppVersion from "@nativescript/appversion";
import * as email from "@nativescript/email";
import moment from "moment";
import Theme from "@nativescript/theme";

import * as platformModule from "@nativescript/core/platform";
import { Router } from "@angular/router";
import { SetupItemViewArgs } from "@nativescript/angular";

@Component({
  selector: "messages-listview",
  standalone: false,
  templateUrl: "./messages.component.html",
  styleUrls: ["./messages.component.css"],
})
export class MessagesComponent implements OnInit {
  [x: string]: any;
  @ViewChild("myListView") listViewComponent!: RadListViewComponent;
  @ViewChild("leftItemStack") leftItemStack!: ListViewGridLayout;
  @ViewChild("rightItemStack") rightItemStack!: ListViewGridLayout;
  items: Message[] = [];
  theme: string = 'ns-light';

  // This pattern makes use of Angular’s dependency injection implementation to inject an instance of the ItemService service into this class.
  // Angular knows about this service because it is included in your app’s main NgModule, defined in app.module.ts.
  constructor(
    private messagesService: MessagesService,
    private router: Router
  ) {
    // throw new Error("Hurra");
  }

  /**
   * Initialize the component with items and theme.
   *
   * @return {void}
   */
  ngOnInit(): void {
    this.items = this.messagesService.getMessages();
    this.theme = Theme.getMode() || 'light';
  }

  get isLightTheme(): boolean {
    const mode = this.theme || Theme.getMode() || 'light';
    return !mode.includes('dark');
  }

  /**
   * A getter for retrieving data items.
   *
   * @return {Message[]} the array of Message objects
   */
  get dataItems(): Message[] {
    return this.items;
  }

  /**
   * Handles the event when an item is reordered.
   *
   * @param {ListViewEventData} args - the event data for the item reorder
   * @return {void}
   */
  public onItemReordered(args: any) {
    console.log(
      "Item reordered. Old index: " +
        args.index +
        " " +
        "new index: " +
        args.data.targetIndex
    );
    this.items = this.messagesService.exchangeMessages(
      args.index,
      args.data.targetIndex
    );
  }

  /**
   * Handles the swiping of a cell in the list view.
   *
   * @param {ListViewEventData} args - event data for the list view
   * @return {void}
   */
  public onCellSwiping(args: any) {
    const swipeView = (args as any)["swipeView"];
    const mainView = (args as any)["mainView"];
    const leftItem = swipeView.getViewById("left-stack") as View;
    const rightItem = swipeView.getViewById("right-stack") as View;

    if (args.data.x > 0) {
      var leftDimensions = View.measureChild(
        <View>leftItem.parent,
        leftItem,
        layout.makeMeasureSpec(Math.abs(args.data.x), layout.EXACTLY),
        layout.makeMeasureSpec(mainView.getMeasuredHeight(), layout.EXACTLY)
      );
      View.layoutChild(
        <View>leftItem.parent,
        leftItem,
        0,
        0,
        leftDimensions.measuredWidth,
        leftDimensions.measuredHeight
      );
      this.hideOtherSwipeTemplateView("left", leftItem, rightItem, mainView);
    } else {
      var rightDimensions = View.measureChild(
        <View>rightItem.parent,
        rightItem,
        layout.makeMeasureSpec(Math.abs(args.data.x), layout.EXACTLY),
        layout.makeMeasureSpec(mainView.getMeasuredHeight(), layout.EXACTLY)
      );

      View.layoutChild(
        <View>rightItem.parent,
        rightItem,
        mainView.getMeasuredWidth() - rightDimensions.measuredWidth,
        0,
        mainView.getMeasuredWidth(),
        rightDimensions.measuredHeight
      );
      this.hideOtherSwipeTemplateView("right", leftItem, rightItem, mainView);
    }
  }

  /**
   * Hides the other swipe template view based on the current swipe view.
   *
   * @param {string} currentSwipeView - the current swipe view
   * @param {View} leftItem - the left item view
   * @param {View} rightItem - the right item view
   * @param {View} mainView - the main view
   */
  private hideOtherSwipeTemplateView(
    currentSwipeView: string,
    leftItem: View,
    rightItem: View,
    mainView: View
  ) {
    switch (currentSwipeView) {
      case "left":
        if (rightItem.getActualSize().width != 0) {
          View.layoutChild(
            <View>leftItem.parent,
            rightItem,
            mainView.getMeasuredWidth(),
            0,
            mainView.getMeasuredWidth(),
            0
          );
        }
        break;
      case "right":
        if (leftItem.getActualSize().width != 0) {
          View.layoutChild(<View>rightItem.parent, leftItem, 0, 0, 0, 0);
        }
        break;
      default:
        break;
    }
  }
  // << angular-listview-swipe-action-multiple

  // >> angular-listview-swipe-action-multiple-limits
  public onSwipeCellStarted(args: any) {
    var swipeLimits = args.data.swipeLimits;
    const width = (args as any)["mainView"].getMeasuredWidth();
    swipeLimits.threshold = width * 0.3; // 20% of whole width
    swipeLimits.left = width * 0.6;
    swipeLimits.right = width * 0.3;
  }
  // << angular-listview-swipe-action-multiple-limits

  public onSwipeCellFinished(args: any) {
    if (args.data.x > 200) {
      console.log("Perform left action");
    } else if (args.data.x < -200) {
      console.log("Perform right action");
    }
    this.animationApplied = false;
  }

  public onLeftSwipeClick(args: any) {
    let index = this.listViewComponent.listView.items.indexOf(
      args.object.bindingContext
    );
    console.log(
      "Button clicked: " + args.object.id + " for item with index: " + index
    );
    if (args.object.id == "btnDelete") {
      let options: ConfirmOptions = {
        title: "Delete",
        message:
          "Are you sure you want to delete the message " +
          this.items[index].title +
          "?",
        okButtonText: "Yes",
        cancelButtonText: "No",
      };

      Dialogs.confirm(options).then((result: boolean) => {
        if (result) {
          this.messagesService.deleteMessage(index);
          this.items = [...this.messagesService.getMessages()];
          if (this.listViewComponent && this.listViewComponent.listView) {
            this.listViewComponent.listView.refresh();
          }
        }
      });
    } else this.router.navigate(["/item", index]);
    this.listViewComponent.listView.notifySwipeToExecuteFinished();
  }

  public onRightSwipeClick(args: any) {
    let index = this.listViewComponent.listView.items.indexOf(
      args.object.bindingContext
    );
    console.log(
      "Button clicked: " + args.object.id + " for item with index: " + index
    );

    let message = this.items[index];

    let text = this.convertText(message.text);

    if (text.startsWith("http")) {
      SocialShare.shareUrl(
        text,
        message.title,
        "How would you like to share the url of " + message.title + "?"
      );
    } else {
      SocialShare.shareText(
        text,
        "How would you like to share " + message.title + "?"
      );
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

  public onAdd() {
    console.log("Add item tapped.");
    this.router.navigate(["/item", "new"]);
  }

  public onFeedback(args?: any) {
    console.log("Feedback item tapped.");
    email.available().then((available: boolean) => {
      console.log("Email available? " + available);
      if (available) {
        AppVersion.getVersionName().then((version: string) => {
          const p: PromptOptions = {
            title: "I appreciate your feedback",
            message: "Your text will be send via email:",
            okButtonText: "OK",
            cancelButtonText: "Cancel",
            // neutralButtonText: "Neutral text",
            // defaultText: "",
            // inputType: inputType.text
          };

          Dialogs.prompt(p).then(
            (result: PromptResult) => {
              if (result.result) {
                {
                  email
                    .compose({
                      subject: "Message reuse " + version,
                      body: result.text,
                      to: ["app.feedback@live.at"],
                    })
                    .then(
                      function () {
                        console.log("Email composer closed");
                      },
                      function (err) {
                        console.log("Error: " + err);
                      }
                    )
                    .catch((error) => {
                      Dialogs.alert("Error: " + error);
                    });
                }
              }
            }
          );
        });
      } else {
        Dialogs.alert("Email not available");
      }
    });
  }

  public isReorder: boolean = false;

  public onReorder() {
    console.log("Reorder item tapped.");
    this.isReorder = !this.isReorder;
  }

  public onInfo() {
    console.log("Info item tapped.");
    AppVersion.getVersionName().then((v: string) => {
      console.log("Your app's version is: " + v);
      let options: AlertOptions = {
        title: "Info",
        message: "Message reuse " + v + " by S.Albert",
        okButtonText: "OK",
      };

      Dialogs.alert(options);
    });
  }
}
