import {aweApplication} from "../awe";
import {ClientActions} from "./../data/actions";
import _ from "lodash";

/**
 * Client actions of a grid: the ones of its groups (commons, tree, editable) that no other component shares (reset and
 * restore are also form actions). They are immediate, so they are silent by default: running them never disables the
 * buttons. The work that goes to the server is a server action of its own, which disables them unless it is silent
 */
const OTHER_ACTIONS = new Set(Object.entries(ClientActions).filter(([group]) => group !== "grid")
  .flatMap(([, actions]) => Object.keys(actions)));
const GRID_ACTIONS = new Set(Object.values(ClientActions.grid).flatMap(actions => Object.keys(actions))
  .filter(type => !OTHER_ACTIONS.has(type)));

// Action controller
aweApplication.service('ActionController',
  ['Storage', 'AweUtilities', 'Action', '$rootScope', '$log', 'Control',
    function (Storage, $utilities, Action, $scope, $log, $control) {

      // Define controller
      let $ctrl = this;

      // Action number
      $ctrl.actionNumber = 0;

      // Action stack initialization
      $ctrl.actionStackList = [];
      $ctrl.asyncStackList = [];
      $ctrl.currentStack = 0;
      $ctrl.actionStackList[$ctrl.currentStack] = [];
      $ctrl.active = null;

      /**
       * Generate an action
       * @param actionData Action data
       * @param addressData Action address
       * @param silent Action is silent
       * @param async Action is async
       * @returns {Action|*} Action generated
       */
      $ctrl.generateAction = function (actionData, addressData, silent, async) {
        let view = addressData.address && addressData.address.view ? addressData.address.view : "base";
        let actionTarget = addressData.address;
        if ("address" in actionData) {
          actionTarget = actionData.address;
        } else if ("target" in actionData) {
          actionTarget = {view: actionData.context || view, component: actionData.target};
        }

        // Update actionData with extra parameters
        return new Action({
          ...actionData,
          actionId: "action-" + $ctrl.actionNumber++,
          callbackTarget: actionTarget,
          silent: actionData.silent || silent || false,
          async: actionData.async || async || false,
          context: actionData.context || addressData.context || "",
          view: view
        });
      };

      /**
       * Launchs an action list
       * @param {Object} data Action list
       * @param {Boolean} addAtBottom Add the action at the bottom of the pile
       * @param {Object} addressData Launcher address and context
       * @public
       */
      $ctrl.addActionList = function (data, addAtBottom, addressData) {

        // Variable definition
        let stack = $ctrl.actionStackList[$ctrl.currentStack];
        let actionList = [];
        let firstAction = true;

        // If data is empty, exit
        if ($utilities.isNull(data)) {
          return;
        }

        // For each action,
        _.each(data, function (actionData) {
          let action = actionData;
          if (!(actionData instanceof Action)) {
            action = $ctrl.generateAction(actionData, addressData, data.silent, data.async);
          }

          // Store action or launch it if it's asynchronous
          if (action.attr("async") && firstAction) {
            // Store action in async list
            $ctrl.asyncStackList.push(action);
            // Run the action
            $ctrl.runAction(action);
          } else {
            actionList.push(action);
            firstAction = false;
          }
        });

        if (!addAtBottom) {
          $ctrl.actionStackList[$ctrl.currentStack] = [...actionList, ...stack];
        } else {
          $ctrl.actionStackList[$ctrl.currentStack] = [...stack, ...actionList];
        }

        // Run first action
        $ctrl.runNext();

        // Return promise which tells if queue is empty
        $ctrl.active = $ctrl.active === null ? $utilities.q.defer() : $ctrl.active;
        return $ctrl.active.promise;
      };

      /**
       * Launches the last stack action and removes it from the stack
       * @public
       */
      $ctrl.runNext = function () {
        // Variable definition
        let  stack = $ctrl.actionStackList[$ctrl.currentStack];
        if (stack.length === 0) {
          $ctrl.enableButtons();
        } else {
          // Retrieve and launch action
          let  action = stack[0];
          if (!action.attr("running")) {
            $ctrl.runAction(action);
          }

          // If action is async, move the action to the other stack and call next action
          if (action.attr("async")) {
            // Store action in async list
            $ctrl.asyncStackList.push(action);
            // Remove from stack
            stack.splice(0, 1);
            // Call next action
            $ctrl.runNext();
          }
        }
      };

      /**
       * Finishes an action
       * @public
       * @param {String} actionId Action identifier
       */
      $ctrl.closeAction = function (actionId) {
        const searchStacks = [$ctrl.asyncStackList, ...$ctrl.actionStackList];
        const currentSyncStack = $ctrl.actionStackList[$ctrl.currentStack];

        // Search in stacks
        _.each(searchStacks, function (stack) {

          // Search action in stack
          let  toBeRemoved = _.remove(stack, function (action) {
            return action.attr("actionId") === actionId;
          });

          // Destroy found actions
          _.map(toBeRemoved, function (action) {
            action.destroy();
          });
        });

        if (currentSyncStack.length === 0) {
          // Enable all buttons
          $ctrl.enableButtons();
        }
      };

      /**
       * Relaunch last action and continue with stack
       * @public
       */
      $ctrl.relaunch = function () {
        $ctrl.runNext();
      };

      /**
       * Deletes the current stack removing all its actions. If the rejected action is in another stack, it deletes only
       * that action and the ones that wait for it there
       * @public
       * @param {Action} [action] Rejected action
       */
      $ctrl.deleteStack = function (action) {
        const found = $ctrl.actionStackList.findIndex(stack => stack.includes(action));
        const stackNumber = found === -1 ? $ctrl.currentStack : found;
        const stack = $ctrl.actionStackList[stackNumber];
        const first = stackNumber === $ctrl.currentStack ? 0 : stack.indexOf(action);
        stack.slice(first).forEach(pending => pending.destroy());
        $ctrl.actionStackList[stackNumber] = stack.slice(0, first);

        if ($ctrl.actionStackList[$ctrl.currentStack].length === 0) {
          $ctrl.enableButtons();
        }
      };

      /**
       * Finishes all actions
       * @public
       */
      $ctrl.closeAllActions = function () {
        // Variable definition
        let searchStacks = [];
        let rejectStack = [];

        // Retrieve all actions to be rejected
        _.each($ctrl.actionStackList, function (stack) {
          rejectStack = [...rejectStack, ...stack];
        });

        // Add also async actions
        rejectStack = [...rejectStack, ...$ctrl.asyncStackList];

        // Empty stacks
        $ctrl.actionStackList[$ctrl.currentStack].length = 0;
        $ctrl.asyncStackList.length = 0;

        // Search action in stack
        _.each(searchStacks, function (action) {
          // Reject action
          action.cancel();
        });

        // Enable all buttons
        $ctrl.enableButtons();
      };

      /**
       * Enables all buttons in screen if actions stack is empty
       * @public
       */
      $ctrl.enableButtons = function () {
        // Set actions running to false
        $utilities.timeout(function () {
          Storage.put("actions-running", false);
        });

        // Resolve active
        if ($ctrl.active !== null) {
          $ctrl.active.resolve();
          $ctrl.active = null;
        }
      };

      /**
       * Check if an action type is a client action of a grid (silent by default)
       * @param {string} type Action type
       * @returns {boolean} The action is a client action of a grid
       */
      $ctrl.isGridAction = function (type) {
        return GRID_ACTIONS.has(type);
      };

      /**
       * Disables all buttons in screen if actions stack is not empty
       */
      $ctrl.disableButtons = function () {
        Storage.put("actions-running", true);
        $utilities.publish("disable-buttons");
      };

      /**
       * Launches the action
       * @param {object} action Action to launch
       * @public
       */
      $ctrl.runAction = function (action) {
        // Disable all buttons, unless the action is silent (the client actions of a grid are silent by default)
        if (!action.attr("silent") && !$ctrl.isGridAction(action.attr("type"))) {
          $ctrl.disableButtons();
        }

        // Run the action
        action.run()
          .then(function () {
            //Accept
            $ctrl.closeAction(action.attr("actionId"));
            $ctrl.runNext();
          }, function () {
            //Reject
            if (action.attr("async")) {
              $ctrl.closeAction(action.attr("actionId"));
            } else {
              $ctrl.deleteStack(action);
            }
          });
      };

      /**
       * Adds a new stack to separate the stack context
       * @public
       */
      $ctrl.addStack = function () {
        // Variable definition
        $ctrl.currentStack++;

        // Generate stack
        $ctrl.actionStackList[$ctrl.currentStack] = [];

        // Run new stack next option (should be empty)
        $ctrl.runNext();
      };

      /**
       * Removes last stack
       * @public
       */
      $ctrl.removeStack = function () {
        // Retrieve pending actions
        let  previousStack = $ctrl.currentStack;
        let  pendingActions = $ctrl.actionStackList[previousStack];

        // Change stack number
        let  nextStack = Math.max(0, $ctrl.currentStack - 1);

        // Set new stack number
        $ctrl.currentStack = nextStack;

        // Concat pending actions
        let  currentActionList = $ctrl.actionStackList[$ctrl.currentStack];
        $ctrl.actionStackList[$ctrl.currentStack] = pendingActions.concat(currentActionList);

        // Delete previous stack
        $ctrl.actionStackList[previousStack] = [];
      };
      /**
       * Send a message
       * @param {Object} scope Component scope
       * @param {String} type Message type
       * @param {String} title Message title
       * @param {String} content Message content
       */
      $ctrl.sendMessage = function (scope, type, title, content) {
        // Send message
        let messageAction = {type: 'message', silent: false};
        // Add message to action
        messageAction.parameters = {
          type: type,
          title: title,
          message: content
        };
        // Send action send message
        $ctrl.addActionList([messageAction], false, {address: {view: scope.view}, context: scope.context});
      };

      /**
       * Finish an action
       * @param {Object} action Action
       * @param {boolean} accept Accept action or not
       */
      $ctrl.finishAction = function (action, accept) {
        if (accept) {
          action.accept();
        } else {
          action.reject();
        }
      };

      /**
       * Accept an action
       * @param {Object} action Action
       */
      $ctrl.acceptAction = function (action) {
        action.accept();
      };

      /**
       * Reject an action
       * @param {Object} action Action
       */
      $ctrl.rejectAction = function (action) {
        action.reject();
      };

      /**
       * Abort an action
       * @param {Object} action Action
       */
      $ctrl.abortAction = function (action) {
        action.abort();
      };

      /**
       * Define a list of action listeners
       * @param {type} listeners
       * @param {type} actions
       * @param {type} scope
       * @param {type} executor
       */
      $ctrl.defineActionListeners = function (listeners, actions, scope, executor) {
        _.each(actions, function (actionOptions, actionId) {
          listeners[actionId] = scope.$on("/action/" + actionId, function (event, action) {
            actionOptions["service"] = executor;
            actionOptions["scope"] = scope;
            $ctrl.resolveAction(action, actionOptions);
          });
        });
      };

      /**
       * Resolve the action if matches
       * @param {type} action
       * @param {object} parameters
       */
      $ctrl.resolveAction = function (action, parameters) {
        let scope = parameters.scope || {};
        let component = scope.component || {};
        let address = component.address || {};
        let check = parameters.check || false;

        // Launch action
        if ($utilities.checkAddress(action.attr("callbackTarget"), address, check)) {
          // Launch method (the action goes last, for the methods that read its attributes, as the value of copy-rows)
          parameters.service[parameters.method]({...action.attr("parameters"), async: action.attr("async"), silent: action.attr("silent")}, scope, action.attr("callbackTarget"), action);

          // Finish action
          $ctrl.acceptAction(action);
        }
      };

      // Take each targeted actions and if target is not defined, reject them
      $ctrl.garbageActionCollector = function() {
        let actions = {...ClientActions.component, ...ClientActions.chart, ...ClientActions.grid.commons,
          ...ClientActions.grid.editable, ...ClientActions.grid.tree, ...ClientActions.map, ...ClientActions.menu, ...ClientActions.pivot,
          ...ClientActions.uploader, ...ClientActions.wizard};
        _.each(actions, function (actionOptions, actionId) {
          $scope.$on("/action/" + actionId, function (event, action) {
            if (!$control.checkOnlyComponent(action.attr("callbackTarget"))) {
              $log.debug("/action/" + actionId + " rejected by garbage collector", action);
              $ctrl.abortAction(action);
            }
          });
        });
      };

      // Run garbage action collector
      $ctrl.garbageActionCollector();
    }
  ]);
